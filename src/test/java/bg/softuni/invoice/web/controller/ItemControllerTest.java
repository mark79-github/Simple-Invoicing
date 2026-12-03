package bg.softuni.invoice.web.controller;

import bg.softuni.invoice.model.bind.ItemEditBindingModel;
import bg.softuni.invoice.model.enumerated.VatValue;
import bg.softuni.invoice.model.service.ItemServiceModel;
import bg.softuni.invoice.model.view.ItemViewModel;
import bg.softuni.invoice.service.CloudinaryService;
import bg.softuni.invoice.service.CompanyService;
import bg.softuni.invoice.service.ItemService;
import bg.softuni.invoice.service.LogService;
import bg.softuni.invoice.service.UserService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static bg.softuni.invoice.constant.GlobalConstants.DEFAULT_ITEM_IMAGE_FILE;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
class ItemControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ItemService itemService;

    @MockitoBean
    private ModelMapper modelMapper;

    @MockitoBean
    private CloudinaryService cloudinaryService;

    @MockitoBean
    private LogService logService;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private CompanyService companyService;

    @Test
    void testAdd_shouldReturnAddViewAndModelAttribute() throws Exception {
        mockMvc.perform(get("/item/add").with(user("test-admin").roles("ADMIN")))
                .andExpect(view().name("item/add"))
                .andExpect(model().attributeExists("itemAddBindingModel"));
    }

    @Test
    void testAddConfirm_withValidInputAndNoImage_shouldRedirectToAll() throws Exception {
        MockMultipartFile emptyImage = new MockMultipartFile("imageUrl", "", "image/jpeg", new byte[0]);

        ItemServiceModel serviceModel = new ItemServiceModel();
        serviceModel.setName("Valid Item");
        serviceModel.setPrice(BigDecimal.TEN);
        serviceModel.setImageUrl(DEFAULT_ITEM_IMAGE_FILE);

        Mockito.when(itemService.getItemByName("Valid Item")).thenReturn(null);
        Mockito.when(modelMapper.map(any(), eq(ItemServiceModel.class))).thenReturn(serviceModel);

        mockMvc.perform(multipart("/item/add").file(emptyImage).with(user("test-admin").roles("ADMIN")).with(csrf())
                        .param("name", "Valid Item")
                        .param("price", "10.00")
                        .param("vatValue", "20"))
                .andExpect(redirectedUrl("all"));

        Mockito.verify(itemService).saveItem(serviceModel);
        Mockito.verify(cloudinaryService, Mockito.never()).uploadImage(any());
    }

    @Test
    void testAddConfirm_withValidInputAndImage_shouldUploadImageAndRedirectToAll() throws Exception {
        MockMultipartFile image = new MockMultipartFile("imageUrl", "item.jpg", "image/jpeg", "image-content".getBytes());

        ItemServiceModel serviceModel = new ItemServiceModel();
        serviceModel.setName("Valid Item");
        serviceModel.setPrice(BigDecimal.TEN);

        Mockito.when(itemService.getItemByName("Valid Item")).thenReturn(null);
        Mockito.when(modelMapper.map(any(), eq(ItemServiceModel.class))).thenReturn(serviceModel);
        Mockito.when(cloudinaryService.uploadImage(image)).thenReturn("https://res.cloudinary.com/test/item.jpg");

        mockMvc.perform(multipart("/item/add").file(image).with(user("test-admin").roles("ADMIN")).with(csrf())
                        .param("name", "Valid Item")
                        .param("price", "10.00")
                        .param("vatValue", "VAT_20"))
                .andExpect(redirectedUrl("all"));

        Mockito.verify(cloudinaryService).uploadImage(image);
        Mockito.verify(itemService).saveItem(serviceModel);
    }

    @Test
    void testAddConfirm_withValidationErrors_shouldRedirectToAdd() throws Exception {
        MockMultipartFile emptyImage = new MockMultipartFile("imageUrl", "", "image/jpeg", new byte[0]);

        mockMvc.perform(multipart("/item/add").file(emptyImage).with(user("test-admin").roles("ADMIN")).with(csrf())
                        .param("name", "")
                        .param("price", "-1")
                        .param("vatValue", ""))
                .andExpect(redirectedUrl("add"))
                .andExpect(flash().attributeExists("itemAddBindingModel"))
                .andExpect(flash().attributeExists("org.springframework.validation.BindingResult.itemAddBindingModel"));
    }

    @Test
    void testAddConfirm_withNameConflict_shouldRedirectToAdd() throws Exception {
        MockMultipartFile emptyImage = new MockMultipartFile("imageUrl", "", "image/jpeg", new byte[0]);

        ItemServiceModel existingItem = new ItemServiceModel();
        existingItem.setId("existing-item-id");
        existingItem.setName("Existing Item");

        Mockito.when(itemService.getItemByName("Existing Item")).thenReturn(existingItem);

        mockMvc.perform(multipart("/item/add")
                        .file(emptyImage)
                        .with(user("test-admin").roles("ADMIN"))
                        .with(csrf())
                        .param("name", "Existing Item")
                        .param("price", "10.00")
                        .param("vatValue", "20"))
                .andExpect(redirectedUrl("add"))
                .andExpect(flash().attributeExists("itemAddBindingModel"))
                .andExpect(flash().attributeExists("org.springframework.validation.BindingResult.itemAddBindingModel"));
    }

    @Test
    void testAll_shouldReturnAllViewWithItemsAndComparator() throws Exception {
        ItemServiceModel firstServiceModel = new ItemServiceModel();
        firstServiceModel.setId("1");
        firstServiceModel.setName("First Item");
        firstServiceModel.setPrice(BigDecimal.TEN);
        firstServiceModel.setVatValue(VatValue.TWENTY);
        firstServiceModel.setImageUrl("/images/first.jpg");
        firstServiceModel.setQuantity(5);

        ItemServiceModel secondServiceModel = new ItemServiceModel();
        secondServiceModel.setId("2");
        secondServiceModel.setName("Second Item");
        secondServiceModel.setPrice(BigDecimal.valueOf(20));
        secondServiceModel.setVatValue(VatValue.TWENTY);
        secondServiceModel.setImageUrl("/images/second.jpg");
        secondServiceModel.setQuantity(3);

        ItemViewModel firstViewModel = new ItemViewModel();
        firstViewModel.setId(firstServiceModel.getId());
        firstViewModel.setName(firstServiceModel.getName());
        firstViewModel.setPrice(firstServiceModel.getPrice());
        firstViewModel.setVatValue(firstServiceModel.getVatValue().name());
        firstViewModel.setImageUrl(firstServiceModel.getImageUrl());
        firstViewModel.setQuantity(firstServiceModel.getQuantity());

        ItemViewModel secondViewModel = new ItemViewModel();
        secondViewModel.setId(secondServiceModel.getId());
        secondViewModel.setName(secondServiceModel.getName());
        secondViewModel.setPrice(secondServiceModel.getPrice());
        secondViewModel.setVatValue(secondServiceModel.getVatValue().name());
        secondViewModel.setImageUrl(secondServiceModel.getImageUrl());
        secondViewModel.setQuantity(secondServiceModel.getQuantity());

        Mockito.when(itemService.getAllItems()).thenReturn(List.of(firstServiceModel, secondServiceModel));
        Mockito.when(modelMapper.map(firstServiceModel, ItemViewModel.class)).thenReturn(firstViewModel);
        Mockito.when(modelMapper.map(secondServiceModel, ItemViewModel.class)).thenReturn(secondViewModel);

        mockMvc.perform(get("/item/all").with(user("test-user").roles("USER")))
                .andExpect(view().name("item/all"))
                .andExpect(model().attributeExists("items"))
                .andExpect(model().attributeExists("comparator"));
    }

    @Test
    void testDetails_shouldReturnDetailsViewAndModelAttribute() throws Exception {
        String itemId = "item-id";

        ItemServiceModel serviceModel = new ItemServiceModel();
        serviceModel.setId(itemId);
        serviceModel.setName("Details Item");
        serviceModel.setPrice(BigDecimal.TEN);
        serviceModel.setVatValue(VatValue.TWENTY);
        serviceModel.setImageUrl("/images/details.jpg");
        serviceModel.setQuantity(7);

        Mockito.when(itemService.getItemById(itemId)).thenReturn(serviceModel);
        Mockito.doAnswer(invocation -> {
            new ModelMapper().map(invocation.getArgument(0), (Object) invocation.getArgument(1));
            return null;
        }).when(modelMapper).map(eq(serviceModel), any(ItemViewModel.class));

        mockMvc.perform(get("/item/details/{id}", itemId).with(user("test-user").roles("USER")))
                .andExpect(view().name("item/details"))
                .andExpect(model().attributeExists("itemViewModel"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("20%")));

        Mockito.verify(modelMapper).map(eq(serviceModel), any(ItemViewModel.class));
    }

    @Test
    void testEdit_shouldReturnEditViewAndModelAttribute() throws Exception {
        String itemId = "item-id";

        ItemServiceModel serviceModel = new ItemServiceModel();
        serviceModel.setId(itemId);
        serviceModel.setName("Update Item");
        serviceModel.setPrice(BigDecimal.TEN);
        serviceModel.setVatValue(VatValue.TWENTY);
        serviceModel.setImageUrl("/images/update.jpg");

        ItemEditBindingModel editBindingModel = new ItemEditBindingModel();
        editBindingModel.setId(serviceModel.getId());
        editBindingModel.setName(serviceModel.getName());
        editBindingModel.setPrice(serviceModel.getPrice());
        editBindingModel.setVatValue(serviceModel.getVatValue().name());
        editBindingModel.setImageUrl(serviceModel.getImageUrl());

        Mockito.when(itemService.getItemById(itemId)).thenReturn(serviceModel);
        Mockito.when(modelMapper.map(serviceModel, ItemEditBindingModel.class)).thenReturn(editBindingModel);

        mockMvc.perform(get("/item/edit/{id}", itemId).with(user("test-admin").roles("ADMIN")))
                .andExpect(view().name("item/edit"))
                .andExpect(model().attributeExists("itemEditBindingModel"));
    }

    @Test
    void testEditConfirm_withValidInputAndNoNewImage_shouldRedirectToDetails() throws Exception {
        String itemId = "item-id";

        MockMultipartFile emptyNewImage = new MockMultipartFile("newImageUrl", "", "image/jpeg", new byte[0]);

        ItemServiceModel serviceModel = new ItemServiceModel();
        serviceModel.setId(itemId);
        serviceModel.setName("Updated Item");
        serviceModel.setPrice(BigDecimal.valueOf(15));
        serviceModel.setImageUrl("/images/existing.jpg");

        Mockito.when(itemService.getItemByName("Updated Item")).thenReturn(null);
        Mockito.when(modelMapper.map(any(ItemEditBindingModel.class), eq(ItemServiceModel.class))).thenReturn(serviceModel);

        mockMvc.perform(multipart("/item/edit/{id}", itemId).file(emptyNewImage).with(request -> {
                            request.setMethod("POST");
                            return request;
                        }).with(user("test-admin").roles("ADMIN")).with(csrf())
                        .param("id", itemId)
                        .param("name", "Updated Item")
                        .param("price", "15.00")
                        .param("vatValue", "20")
                        .param("imageUrl", "/images/existing.jpg"))
                .andExpect(redirectedUrl("/item/details/" + itemId));

        Mockito.verify(itemService).saveItem(serviceModel);
        Mockito.verify(cloudinaryService, Mockito.never()).uploadImage(any());
    }

    @Test
    void testEditConfirm_withValidInputAndNewImage_shouldUploadImageAndRedirectToDetails() throws Exception {
        String itemId = "item-id";

        MockMultipartFile newImage = new MockMultipartFile("newImageUrl", "updated.jpg", "image/jpeg", "updated-image-content".getBytes());

        ItemServiceModel serviceModel = new ItemServiceModel();
        serviceModel.setId(itemId);
        serviceModel.setName("Updated Item");
        serviceModel.setPrice(BigDecimal.valueOf(15));

        Mockito.when(itemService.getItemByName("Updated Item")).thenReturn(null);
        Mockito.when(modelMapper.map(any(ItemEditBindingModel.class), eq(ItemServiceModel.class))).thenReturn(serviceModel);
        Mockito.when(cloudinaryService.uploadImage(newImage)).thenReturn("https://res.cloudinary.com/test/updated.jpg");

        mockMvc.perform(multipart("/item/edit/{id}", itemId).file(newImage).with(request -> {
                            request.setMethod("POST");
                            return request;
                        }).with(user("test-admin").roles("ADMIN")).with(csrf())
                        .param("id", itemId)
                        .param("name", "Updated Item")
                        .param("price", "15.00")
                        .param("vatValue", "VAT_20")
                        .param("imageUrl", "/images/existing.jpg"))
                .andExpect(redirectedUrl("/item/details/" + itemId));

        Mockito.verify(cloudinaryService).uploadImage(newImage);
        Mockito.verify(itemService).saveItem(serviceModel);
    }

    @Test
    void testEditConfirm_withValidationErrors_shouldRedirectToEdit() throws Exception {
        String itemId = "item-id";

        mockMvc.perform(post("/item/edit/{id}", itemId).with(user("test-admin").roles("ADMIN")).with(csrf())
                        .param("id", itemId)
                        .param("name", "")
                        .param("price", "-1")
                        .param("vatValue", "")
                        .param("imageUrl", ""))
                .andExpect(redirectedUrl(itemId))
                .andExpect(flash().attributeExists("itemEditBindingModel"))
                .andExpect(flash().attributeExists("org.springframework.validation.BindingResult.itemEditBindingModel"));
    }

    @Test
    void testEditConfirm_withNameConflict_shouldRedirectToEdit() throws Exception {
        String itemId = "item-id";

        MockMultipartFile emptyNewImage = new MockMultipartFile("newImageUrl", "", "image/jpeg", new byte[0]);

        ItemServiceModel conflictingItem = new ItemServiceModel();
        conflictingItem.setId("different-item-id");
        conflictingItem.setName("Existing Item");

        Mockito.when(itemService.getItemByName("Existing Item")).thenReturn(conflictingItem);

        mockMvc.perform(multipart("/item/edit/{id}", itemId).file(emptyNewImage).with(request -> {
                            request.setMethod("POST");
                            return request;
                        }).with(user("test-admin").roles("ADMIN")).with(csrf())
                        .param("id", itemId)
                        .param("name", "Existing Item")
                        .param("price", "10.00")
                        .param("vatValue", "20")
                        .param("imageUrl", "/images/existing.jpg"))
                .andExpect(redirectedUrl(itemId))
                .andExpect(flash().attributeExists("itemEditBindingModel"))
                .andExpect(flash().attributeExists("org.springframework.validation.BindingResult.itemEditBindingModel"));
    }
}
