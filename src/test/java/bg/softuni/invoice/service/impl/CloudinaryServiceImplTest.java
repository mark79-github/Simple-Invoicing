package bg.softuni.invoice.service.impl;

import com.cloudinary.Cloudinary;
import com.cloudinary.Uploader;
import org.apache.commons.lang3.SystemUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CloudinaryServiceImplTest {

    private static final String IMAGE_URL = "https://mocked_url";
    private static final String MOCK_FILE_CONTENT = "Hello World";
    private static final Map<String, String> MOCK_RESPONSE_MAP = Map.of("url", IMAGE_URL);

    @InjectMocks
    private CloudinaryServiceImpl cloudinaryService;

    @Mock
    private Cloudinary cloudinary;

    @Mock
    private Uploader uploader;

    @Test
    void testUploadImage_shouldReturnUrlCorrectly() throws IOException {
        MultipartFile multipartFile = createMockMultipartFile();
        when(cloudinary.uploader()).thenReturn(uploader);
        when(uploader.upload(any(), any())).thenAnswer(invocation -> {
            File file = invocation.getArgument(0);
            assertThat(Files.readAllBytes(file.toPath())).isEqualTo(multipartFile.getBytes());
            if (SystemUtils.IS_OS_UNIX) {
                assertThat(Files.getPosixFilePermissions(file.toPath()))
                        .isEqualTo(PosixFilePermissions.fromString("rw-------"));
            }
            assertThat((Map<?, ?>) invocation.getArgument(1)).isEmpty();
            return MOCK_RESPONSE_MAP;
        });

        assertThat(cloudinaryService.uploadImage(multipartFile)).isEqualTo(IMAGE_URL);
        ArgumentCaptor<File> file = ArgumentCaptor.forClass(File.class);
        verify(uploader).upload(file.capture(), any());
        assertThat(file.getValue()).doesNotExist();
        verify(cloudinary, times(1)).uploader();
    }

    @Test
    void testUploadImage_shouldThrowException_whenUploadFails() throws IOException {
        MultipartFile multipartFile = createMockMultipartFile();
        IOException failure = new IOException("upload failed");
        when(cloudinary.uploader()).thenReturn(uploader);
        when(uploader.upload(any(), any())).thenThrow(failure);

        assertSame(failure, assertThrows(IOException.class, () -> cloudinaryService.uploadImage(multipartFile)));
        ArgumentCaptor<File> file = ArgumentCaptor.forClass(File.class);
        verify(uploader).upload(file.capture(), any());
        assertThat(file.getValue()).doesNotExist();
    }

    @Test
    void testUploadImage_shouldCleanUp_whenTransferFails() throws IOException {
        MultipartFile multipartFile = mock(MultipartFile.class);
        IOException failure = new IOException("transfer failed");
        doAnswer(invocation -> {
            assertThat((File) invocation.getArgument(0)).exists();
            throw failure;
        }).when(multipartFile).transferTo(any(File.class));

        assertSame(failure, assertThrows(IOException.class, () -> cloudinaryService.uploadImage(multipartFile)));
        ArgumentCaptor<File> file = ArgumentCaptor.forClass(File.class);
        verify(multipartFile).transferTo(file.capture());
        assertThat(file.getValue()).doesNotExist();
        verify(cloudinary, never()).uploader();
    }

    @Test
    void testUploadImage_shouldCleanUp_whenResponseHasNoUrl() throws IOException {
        MultipartFile multipartFile = createMockMultipartFile();
        when(cloudinary.uploader()).thenReturn(uploader);
        when(uploader.upload(any(), any())).thenReturn(Map.of());

        assertThrows(NullPointerException.class, () -> cloudinaryService.uploadImage(multipartFile));
        ArgumentCaptor<File> file = ArgumentCaptor.forClass(File.class);
        verify(uploader).upload(file.capture(), any());
        assertThat(file.getValue()).doesNotExist();
    }

    private MultipartFile createMockMultipartFile() {
        return new MockMultipartFile("sourceFile.tmp", MOCK_FILE_CONTENT.getBytes());
    }
}
