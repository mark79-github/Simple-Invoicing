package bg.softuni.invoice.web.controller;

import bg.softuni.invoice.model.bind.UserProfileBindingModel;
import bg.softuni.invoice.model.entity.User;
import bg.softuni.invoice.model.service.UserServiceModel;
import bg.softuni.invoice.repository.UserRepository;
import bg.softuni.invoice.service.RoleService;
import bg.softuni.invoice.service.UserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.validation.BindingResult;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import java.util.Optional;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleService roleService;

    @Mock
    private UserService service;

    @AfterEach
    void clear() {
        this.userRepository.deleteAll();
    }

    @Test
    void login_shouldReturnCorrectView() throws Exception {
        this.mockMvc
                .perform(get("/user/login"))
                .andExpect(view().name("user/login"));
    }

    @Test
    void login_withLoggedInUserShouldReturnErrorView() throws Exception {
        this.mockMvc
                .perform(get("/user/login").with(user("test-user").roles("USER")))
                .andExpect(status().is4xxClientError())
                .andExpect(forwardedUrl("/error"));
    }

    @Test
    void register_shouldReturnCorrectView() throws Exception {
        this.mockMvc
                .perform(get("/user/register"))
                .andExpect(model().attributeExists("userRegisterBindingModel"))
                .andExpect(view().name("user/register"));
    }

    @Test
    void register_registerSuccessfullyRedirect() throws Exception {
        this.mockMvc
                .perform(post("/user/register")
                        .with(csrf())
                        .param("username", "admin@admin.com")
                        .param("firstName", "Admin")
                        .param("lastName", "Admin")
                        .param("password", "admin")
                        .param("confirmPassword", "admin")
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(view().name("redirect:login"));

        Assertions.assertEquals(1, this.userRepository.count());
    }

    @Test
    void register_whenBindingResultHasErrorsRedirect() throws Exception {
        this.mockMvc
                .perform(post("/user/register")
                        .with(csrf())
                        .param("username", "")
                        .param("firstName", "")
                        .param("lastName", "")
                        .param("password", "")
                        .param("confirmPassword", "")
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(view().name("redirect:register"));
    }

    @Test
    void register_whenUsernameAlreadyExistsRedirect() throws Exception {

        this.mockMvc
                .perform(post("/user/register")
                        .with(csrf())
                        .param("username", "admin@admin.com")
                        .param("firstName", "Admin")
                        .param("lastName", "Admin")
                        .param("password", "admin")
                        .param("confirmPassword", "admin")
                );

        this.mockMvc
                .perform(post("/user/register")
                        .with(csrf())
                        .param("username", "admin@admin.com")
                        .param("firstName", "Test")
                        .param("lastName", "Test")
                        .param("password", "test")
                        .param("confirmPassword", "test")
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(view().name("redirect:register"));
    }

    @Test
    void register_withLoggedInUserShouldReturnErrorView() throws Exception {
        this.mockMvc
                .perform(get("/user/register").with(user("test-user").roles("USER")))
                .andExpect(status().is4xxClientError())
                .andExpect(forwardedUrl("/error"));
    }

    @Test
    void all_withLoggedInRootUserShouldReturnCorrectView() throws Exception {
        this.mockMvc
                .perform(get("/user/all").with(user("test-root").roles("ROOT")))
                .andExpect(model().attributeExists("users"))
                .andExpect(model().attributeExists("comparator"))
                .andExpect(view().name("user/all"));
    }

    @Test
    void all_withLoggedInAdminOrUserShouldReturnCorrectViewAdmin() throws Exception {
        this.mockMvc
                .perform(get("/user/all").with(user("test-admin").roles("ADMIN")))
                .andExpect(view().name("error"));
    }

    @Test
    void register_passwordMismatchPreservesInputAndReportsError() throws Exception {
        this.mockMvc.perform(post("/user/register").with(csrf())
                        .param("username", "admin@admin.com")
                        .param("firstName", "Admin").param("lastName", "Admin")
                        .param("password", "admin").param("confirmPassword", "other"))
                .andExpect(view().name("redirect:register"))
                .andExpect(flash().attributeExists("userRegisterBindingModel"))
                .andExpect(result -> {
                    BindingResult errors = (BindingResult) result.getFlashMap().get(
                            "org.springframework.validation.BindingResult.userRegisterBindingModel");
                    Assertions.assertNotNull(errors);
                    Assertions.assertTrue(errors.hasFieldErrors("confirmPassword"));
                });
        Assertions.assertEquals(0, this.userRepository.count());
    }

    @Test
    void profile_displaysAndPreservesProfile() {
        UserController controller = new UserController(service, new ModelMapper());
        UserServiceModel existing = new UserServiceModel();
        existing.setUsername("admin@admin.com");
        existing.setFirstName("Admin");
        existing.setLastName("Admin");
        Mockito.when(service.getUserByName("admin@admin.com")).thenReturn(Optional.of(existing));

        ExtendedModelMap profileModel = new ExtendedModelMap();
        Assertions.assertEquals("user/profile", controller.profile("admin@admin.com", profileModel));
        UserProfileBindingModel profile = (UserProfileBindingModel) profileModel.get("userProfileBindingModel");
        Assertions.assertEquals("Admin", profile.getFirstName());
        UserProfileBindingModel preserved = new UserProfileBindingModel();
        profileModel.addAttribute("userProfileBindingModel", preserved);
        controller.profile("admin@admin.com", profileModel);
        Assertions.assertSame(preserved, profileModel.get("userProfileBindingModel"));
    }

    @Test
    void profile_invalidUpdatePreservesInput() {
        UserController controller = new UserController(service, new ModelMapper());
        UserProfileBindingModel profile = new UserProfileBindingModel();
        profile.setFirstName("First");
        profile.setLastName("Name");
        BindingResult errors = Mockito.mock(BindingResult.class);
        Mockito.when(errors.hasErrors()).thenReturn(true);
        RedirectAttributesModelMap redirect = new RedirectAttributesModelMap();
        User principal = new User();
        principal.setUsername("admin@admin.com");
        Assertions.assertEquals("redirect:profile", controller.profileConfirm(profile, errors, redirect,
                principal, "admin@admin.com", new ExtendedModelMap()));
        Assertions.assertSame(profile, redirect.getFlashAttributes().get("userProfileBindingModel"));
        Assertions.assertSame(errors, redirect.getFlashAttributes().get("org.springframework.validation.BindingResult.userProfileBindingModel"));
        Assertions.assertEquals("admin@admin.com", redirect.get("id"));
        Mockito.verify(service, Mockito.never()).editUserData(Mockito.any());
    }

    @Test
    void profile_validUpdateSavesChanges() {
        UserController controller = new UserController(service, new ModelMapper());
        UserServiceModel existing = new UserServiceModel();
        existing.setUsername("admin@admin.com");
        Mockito.when(service.getUserByName("admin@admin.com")).thenReturn(Optional.of(existing));
        UserProfileBindingModel profile = new UserProfileBindingModel();
        profile.setFirstName("First");
        profile.setLastName("Name");
        BindingResult errors = Mockito.mock(BindingResult.class);
        User principal = new User();
        principal.setUsername("admin@admin.com");
        Assertions.assertEquals("redirect:/home", controller.profileConfirm(profile, errors,
                new RedirectAttributesModelMap(), principal, "admin@admin.com", new ExtendedModelMap()));
        Assertions.assertEquals("First", existing.getFirstName());
        Assertions.assertEquals("Name", existing.getLastName());
        Mockito.verify(service).editUserData(existing);
        Mockito.verify(service).loadUserByUsername("admin@admin.com");
    }

    @Test
    void profile_missingUserThrows() {
        UserController controller = new UserController(service, new ModelMapper());
        Mockito.when(service.getUserByName("admin@admin.com")).thenReturn(Optional.empty());
        Assertions.assertThrows(UsernameNotFoundException.class, () -> controller.profile("admin@admin.com", new ExtendedModelMap()));
    }

    @Test
    void rootActions_delegateToUserService() {
        UserController controller = new UserController(service, new ModelMapper());
        Assertions.assertEquals("redirect:/user/all", controller.setAdminRole("id"));
        Assertions.assertEquals("redirect:/user/all", controller.setUserRole("id"));
        Assertions.assertEquals("redirect:/user/all", controller.setEnabled("id"));
        Assertions.assertEquals("redirect:/user/all", controller.setDisabled("id"));
        Mockito.verify(service).setAdmin("id");
        Mockito.verify(service).setUser("id");
        Mockito.verify(service).setUserEnabled("id");
        Mockito.verify(service).setUserDisabled("id");
    }

    @Test
    void profileAndRootActions_rejectUnauthorizedRequests() throws Exception {
        this.mockMvc.perform(get("/user/profile").param("id", "other@admin.com")
                        .with(user("admin@admin.com").roles("USER")))
                .andExpect(view().name("error"))
                .andExpect(model().attribute("message", "Access Denied"));
        for (String action : new String[]{"set-admin", "set-user", "set-enabled", "set-disabled"}) {
            this.mockMvc.perform(post("/user/" + action + "/id").with(user("test-user").roles("USER"))
                            .with(csrf()))
                    .andExpect(view().name("error"))
                    .andExpect(model().attribute("message", "Access Denied"));
            this.mockMvc.perform(post("/user/" + action + "/id").with(user("test-root").roles("ROOT")))
                    .andExpect(status().isForbidden());
        }
    }
}
