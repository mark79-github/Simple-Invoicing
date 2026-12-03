package bg.softuni.invoice.web.controller;

import bg.softuni.invoice.model.bind.CompanyAddBindingModel;
import bg.softuni.invoice.model.bind.CompanyEditBindingModel;
import bg.softuni.invoice.model.service.CompanyServiceModel;
import bg.softuni.invoice.model.view.CompanyViewModel;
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
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
class CompanyControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CompanyService companyService;

    @MockitoBean
    private ModelMapper modelMapper;

    @MockitoBean
    private LogService logService;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private ItemService itemService;

    @Test
    void testAddConfirm_withValidInput_shouldRedirectToAll() throws Exception {
        CompanyAddBindingModel validModel = new CompanyAddBindingModel();
        validModel.setName("Valid Name");
        validModel.setAddress("Valid Address");
        validModel.setUniqueIdentifier("123456789");

        CompanyServiceModel serviceModel = new CompanyServiceModel();
        serviceModel.setName(validModel.getName());
        serviceModel.setAddress(validModel.getAddress());
        serviceModel.setUniqueIdentifier(validModel.getUniqueIdentifier());

        Mockito.when(companyService.getCompanyByName(validModel.getName())).thenReturn(null);
        Mockito.when(companyService.getCompanyByUniqueIdentifier(validModel.getUniqueIdentifier())).thenReturn(null);
        Mockito.when(modelMapper.map(validModel, CompanyServiceModel.class)).thenReturn(serviceModel);

        mockMvc.perform(post("/company/add").with(user("test-admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .with(csrf())
                        .param("name", validModel.getName())
                        .param("address", validModel.getAddress())
                        .param("uniqueIdentifier", validModel.getUniqueIdentifier()))
                .andExpect(redirectedUrl("/company/all"));
    }

    @Test
    void testAddConfirm_withNameConflict_shouldRedirectToAdd() throws Exception {
        CompanyAddBindingModel conflictingModel = new CompanyAddBindingModel();
        conflictingModel.setName("Existing Company");
        conflictingModel.setAddress("New Address");
        conflictingModel.setUniqueIdentifier("123456789");

        CompanyServiceModel conflictingServiceModel = new CompanyServiceModel();
        conflictingServiceModel.setName(conflictingModel.getName());

        Mockito.when(companyService.getCompanyByName(conflictingModel.getName())).thenReturn(conflictingServiceModel);

        mockMvc.perform(post("/company/add").with(user("test-admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .with(csrf())
                        .param("name", conflictingModel.getName())
                        .param("address", conflictingModel.getAddress())
                        .param("uniqueIdentifier", conflictingModel.getUniqueIdentifier()))
                .andExpect(redirectedUrl("add"))
                .andExpect(flash().attributeExists("companyAddBindingModel"))
                .andExpect(flash().attributeExists("org.springframework.validation.BindingResult.companyAddBindingModel"));
    }

    @Test
    void testAddConfirm_withUniqueIdentifierConflict_shouldRedirectToAdd() throws Exception {
        CompanyAddBindingModel conflictingModel = new CompanyAddBindingModel();
        conflictingModel.setName("New Company");
        conflictingModel.setAddress("New Address");
        conflictingModel.setUniqueIdentifier("987654321");

        CompanyServiceModel conflictingServiceModel = new CompanyServiceModel();
        conflictingServiceModel.setUniqueIdentifier(conflictingModel.getUniqueIdentifier());

        Mockito.when(companyService.getCompanyByName(conflictingModel.getName())).thenReturn(null);
        Mockito.when(companyService.getCompanyByUniqueIdentifier(conflictingModel.getUniqueIdentifier())).thenReturn(conflictingServiceModel);

        mockMvc.perform(post("/company/add").with(user("test-admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .with(csrf())
                        .param("name", conflictingModel.getName())
                        .param("address", conflictingModel.getAddress())
                        .param("uniqueIdentifier", conflictingModel.getUniqueIdentifier()))
                .andExpect(redirectedUrl("add"))
                .andExpect(flash().attributeExists("companyAddBindingModel"))
                .andExpect(flash().attributeExists("org.springframework.validation.BindingResult.companyAddBindingModel"));
    }

    @Test
    void testAddConfirm_withValidationErrors_shouldRedirectToAdd() throws Exception {
        mockMvc.perform(post("/company/add").with(user("test-admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .with(csrf())
                        .param("name", "")
                        .param("address", "")
                        .param("uniqueIdentifier", "invalid"))
                .andExpect(redirectedUrl("add"))
                .andExpect(flash().attributeExists("companyAddBindingModel"))
                .andExpect(flash().attributeExists("org.springframework.validation.BindingResult.companyAddBindingModel"));
    }

    @Test
    void testAdd_shouldReturnAddViewAndModelAttribute() throws Exception {
        mockMvc.perform(get("/company/add").with(user("test-admin").roles("ADMIN")))
                .andExpect(view().name("company/add"))
                .andExpect(model().attributeExists("companyAddBindingModel"));
    }

    @Test
    void testAll_shouldReturnAllViewWithCompaniesAndComparator() throws Exception {
        CompanyServiceModel firstServiceModel = new CompanyServiceModel();
        firstServiceModel.setId("1");
        firstServiceModel.setName("First Company");
        firstServiceModel.setAddress("First Address");
        firstServiceModel.setUniqueIdentifier("111111111");

        CompanyServiceModel secondServiceModel = new CompanyServiceModel();
        secondServiceModel.setId("2");
        secondServiceModel.setName("Second Company");
        secondServiceModel.setAddress("Second Address");
        secondServiceModel.setUniqueIdentifier("222222222");

        CompanyViewModel firstViewModel = new CompanyViewModel();
        firstViewModel.setId(firstServiceModel.getId());
        firstViewModel.setName(firstServiceModel.getName());
        firstViewModel.setAddress(firstServiceModel.getAddress());
        firstViewModel.setUniqueIdentifier(firstServiceModel.getUniqueIdentifier());

        CompanyViewModel secondViewModel = new CompanyViewModel();
        secondViewModel.setId(secondServiceModel.getId());
        secondViewModel.setName(secondServiceModel.getName());
        secondViewModel.setAddress(secondServiceModel.getAddress());
        secondViewModel.setUniqueIdentifier(secondServiceModel.getUniqueIdentifier());

        Mockito.when(companyService.getAllCompanies()).thenReturn(List.of(firstServiceModel, secondServiceModel));
        Mockito.when(modelMapper.map(firstServiceModel, CompanyViewModel.class)).thenReturn(firstViewModel);
        Mockito.when(modelMapper.map(secondServiceModel, CompanyViewModel.class)).thenReturn(secondViewModel);

        mockMvc.perform(get("/company/all").with(user("test-user").roles("USER")))
                .andExpect(view().name("company/all"))
                .andExpect(model().attributeExists("companies"))
                .andExpect(model().attributeExists("comparator"));
    }

    @Test
    void testEdit_shouldReturnEditViewAndModelAttribute() throws Exception {
        String companyId = "company-id";

        CompanyServiceModel serviceModel = new CompanyServiceModel();
        serviceModel.setId(companyId);
        serviceModel.setName("Existing Company");
        serviceModel.setAddress("Existing Address");
        serviceModel.setUniqueIdentifier("123456789");

        CompanyEditBindingModel editBindingModel = new CompanyEditBindingModel();
        editBindingModel.setId(serviceModel.getId());
        editBindingModel.setName(serviceModel.getName());
        editBindingModel.setAddress(serviceModel.getAddress());
        editBindingModel.setUniqueIdentifier(serviceModel.getUniqueIdentifier());

        Mockito.when(companyService.getCompanyById(companyId)).thenReturn(serviceModel);
        Mockito.when(modelMapper.map(serviceModel, CompanyEditBindingModel.class)).thenReturn(editBindingModel);

        mockMvc.perform(get("/company/edit/{id}", companyId).with(user("test-admin").roles("ADMIN")))
                .andExpect(view().name("company/edit"))
                .andExpect(model().attributeExists("companyEditBindingModel"));
    }

    @Test
    void testEditConfirm_withValidInput_shouldRedirectToDetails() throws Exception {
        String companyId = "company-id";

        CompanyEditBindingModel editBindingModel = new CompanyEditBindingModel();
        editBindingModel.setId(companyId);
        editBindingModel.setName("Updated Company");
        editBindingModel.setAddress("Updated Address");
        editBindingModel.setUniqueIdentifier("123456789");

        CompanyServiceModel serviceModel = new CompanyServiceModel();
        serviceModel.setId(companyId);
        serviceModel.setName(editBindingModel.getName());
        serviceModel.setAddress(editBindingModel.getAddress());
        serviceModel.setUniqueIdentifier(editBindingModel.getUniqueIdentifier());

        Mockito.when(companyService.getCompanyByName(editBindingModel.getName())).thenReturn(null);
        Mockito.when(companyService.getCompanyByUniqueIdentifier(editBindingModel.getUniqueIdentifier())).thenReturn(null);
        Mockito.when(modelMapper.map(any(CompanyEditBindingModel.class), eq(CompanyServiceModel.class))).thenReturn(serviceModel);

        mockMvc.perform(post("/company/edit/{id}", companyId).with(user("test-admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .with(csrf())
                        .param("id", editBindingModel.getId())
                        .param("name", editBindingModel.getName())
                        .param("address", editBindingModel.getAddress())
                        .param("uniqueIdentifier", editBindingModel.getUniqueIdentifier()))
                .andExpect(redirectedUrl("/company/details/" + companyId));

        Mockito.verify(companyService).editCompany(serviceModel);
    }

    @Test
    void testEditConfirm_withValidationErrors_shouldRedirectToEdit() throws Exception {
        String companyId = "company-id";

        mockMvc.perform(post("/company/edit/{id}", companyId).with(user("test-admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .with(csrf())
                        .param("id", companyId)
                        .param("name", "")
                        .param("address", "")
                        .param("uniqueIdentifier", "invalid"))
                .andExpect(redirectedUrl(companyId))
                .andExpect(flash().attributeExists("companyEditBindingModel"))
                .andExpect(flash().attributeExists("org.springframework.validation.BindingResult.companyEditBindingModel"));
    }

    @Test
    void testEditConfirm_withNameConflict_shouldRedirectToEdit() throws Exception {
        String companyId = "company-id";

        CompanyEditBindingModel editBindingModel = new CompanyEditBindingModel();
        editBindingModel.setId(companyId);
        editBindingModel.setName("Existing Company");
        editBindingModel.setAddress("Updated Address");
        editBindingModel.setUniqueIdentifier("123456789");

        CompanyServiceModel conflictingServiceModel = new CompanyServiceModel();
        conflictingServiceModel.setId("different-company-id");
        conflictingServiceModel.setName(editBindingModel.getName());

        Mockito.when(companyService.getCompanyByName(editBindingModel.getName())).thenReturn(conflictingServiceModel);

        mockMvc.perform(post("/company/edit/{id}", companyId).with(user("test-admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .with(csrf())
                        .param("id", editBindingModel.getId())
                        .param("name", editBindingModel.getName())
                        .param("address", editBindingModel.getAddress())
                        .param("uniqueIdentifier", editBindingModel.getUniqueIdentifier()))
                .andExpect(redirectedUrl(companyId))
                .andExpect(flash().attributeExists("companyEditBindingModel"))
                .andExpect(flash().attributeExists("org.springframework.validation.BindingResult.companyEditBindingModel"));
    }

    @Test
    void testEditConfirm_withUniqueIdentifierConflict_shouldRedirectToEdit() throws Exception {
        String companyId = "company-id";

        CompanyEditBindingModel editBindingModel = new CompanyEditBindingModel();
        editBindingModel.setId(companyId);
        editBindingModel.setName("Updated Company");
        editBindingModel.setAddress("Updated Address");
        editBindingModel.setUniqueIdentifier("123456789");

        CompanyServiceModel conflictingServiceModel = new CompanyServiceModel();
        conflictingServiceModel.setId("different-company-id");
        conflictingServiceModel.setUniqueIdentifier(editBindingModel.getUniqueIdentifier());

        Mockito.when(companyService.getCompanyByName(editBindingModel.getName())).thenReturn(null);
        Mockito.when(companyService.getCompanyByUniqueIdentifier(editBindingModel.getUniqueIdentifier())).thenReturn(conflictingServiceModel);

        mockMvc.perform(post("/company/edit/{id}", companyId).with(user("test-admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .with(csrf())
                        .param("id", editBindingModel.getId())
                        .param("name", editBindingModel.getName())
                        .param("address", editBindingModel.getAddress())
                        .param("uniqueIdentifier", editBindingModel.getUniqueIdentifier()))
                .andExpect(redirectedUrl(companyId))
                .andExpect(flash().attributeExists("companyEditBindingModel"))
                .andExpect(flash().attributeExists("org.springframework.validation.BindingResult.companyEditBindingModel"));
    }

    @Test
    void testDetails_shouldReturnDetailsViewAndModelAttribute() throws Exception {
        String companyId = "company-id";

        CompanyServiceModel serviceModel = new CompanyServiceModel();
        serviceModel.setId(companyId);
        serviceModel.setName("Existing Company");
        serviceModel.setAddress("Existing Address");
        serviceModel.setUniqueIdentifier("123456789");

        CompanyViewModel viewModel = new CompanyViewModel();
        viewModel.setId(serviceModel.getId());
        viewModel.setName(serviceModel.getName());
        viewModel.setAddress(serviceModel.getAddress());
        viewModel.setUniqueIdentifier(serviceModel.getUniqueIdentifier());

        Mockito.when(companyService.getCompanyById(companyId)).thenReturn(serviceModel);
        Mockito.when(modelMapper.map(serviceModel, CompanyViewModel.class)).thenReturn(viewModel);

        mockMvc.perform(get("/company/details/{id}", companyId).with(user("test-user").roles("USER")))
                .andExpect(view().name("company/details"))
                .andExpect(model().attributeExists("companyViewModel"));
    }
}
