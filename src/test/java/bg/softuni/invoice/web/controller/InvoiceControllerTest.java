package bg.softuni.invoice.web.controller;

import bg.softuni.invoice.model.entity.Role;
import bg.softuni.invoice.model.entity.User;
import bg.softuni.invoice.model.enumerated.PaymentType;
import bg.softuni.invoice.model.enumerated.StatusType;
import bg.softuni.invoice.model.enumerated.VatValue;
import bg.softuni.invoice.model.service.CompanyServiceModel;
import bg.softuni.invoice.model.service.InvoiceServiceModel;
import bg.softuni.invoice.model.service.ItemServiceModel;
import bg.softuni.invoice.model.view.CompanyViewModel;
import bg.softuni.invoice.model.view.CompanyViewSelectModel;
import bg.softuni.invoice.model.view.InvoiceViewModel;
import bg.softuni.invoice.model.view.UserViewModel;
import bg.softuni.invoice.service.CompanyService;
import bg.softuni.invoice.service.InvoiceService;
import bg.softuni.invoice.service.ItemService;
import bg.softuni.invoice.service.LogService;
import bg.softuni.invoice.service.UserService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.validation.BindingResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static bg.softuni.invoice.constant.GlobalConstants.CART_ITEMS_COUNT;
import static bg.softuni.invoice.constant.GlobalConstants.CART_TOTAL_PRICE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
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
class InvoiceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CompanyService companyService;

    @MockitoBean
    private InvoiceService invoiceService;

    @MockitoBean
    private ItemService itemService;

    @MockitoBean
    private ModelMapper modelMapper;

    @MockitoBean
    private LogService logService;

    @MockitoBean
    private UserService userService;

    @Test
    void testAdd_shouldReturnAddViewAndModelAttributes() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("cart", new LinkedHashMap<>());

        CompanyServiceModel senderServiceModel = new CompanyServiceModel();
        senderServiceModel.setId("sender-id");
        senderServiceModel.setName("Sender Company");

        CompanyServiceModel receiverServiceModel = new CompanyServiceModel();
        receiverServiceModel.setId("receiver-id");
        receiverServiceModel.setName("Receiver Company");

        CompanyViewSelectModel senderViewModel = new CompanyViewSelectModel();
        senderViewModel.setId(senderServiceModel.getId());
        senderViewModel.setName(senderServiceModel.getName());

        CompanyViewSelectModel receiverViewModel = new CompanyViewSelectModel();
        receiverViewModel.setId(receiverServiceModel.getId());
        receiverViewModel.setName(receiverServiceModel.getName());

        Mockito.when(companyService.getSupplierCompany(true)).thenReturn(List.of(senderServiceModel));
        Mockito.when(companyService.getSupplierCompany(false)).thenReturn(List.of(receiverServiceModel));
        Mockito.when(modelMapper.map(senderServiceModel, CompanyViewSelectModel.class)).thenReturn(senderViewModel);
        Mockito.when(modelMapper.map(receiverServiceModel, CompanyViewSelectModel.class)).thenReturn(receiverViewModel);

        mockMvc.perform(get("/invoice/add")
                        .with(user("test-user").roles("USER"))
                        .session(session))
                .andExpect(view().name("invoice/add"))
                .andExpect(model().attributeExists("invoiceAddBindingModel"))
                .andExpect(model().attributeExists("senderCompany"))
                .andExpect(model().attributeExists("receiverCompanies"));
    }

    @Test
    void testAdd_shouldSetTotalValueWhenCartIsNotEmpty() throws Exception {
        MockHttpSession session = new MockHttpSession();

        Map<String, Integer> cart = new LinkedHashMap<>();
        cart.put("item-id", 2);

        session.setAttribute("cart", cart);
        session.setAttribute("totalPrice", BigDecimal.valueOf(20));

        Mockito.when(companyService.getSupplierCompany(true)).thenReturn(List.of());
        Mockito.when(companyService.getSupplierCompany(false)).thenReturn(List.of());

        mockMvc.perform(get("/invoice/add")
                        .with(user("test-user").roles("USER"))
                        .session(session))
                .andExpect(view().name("invoice/add"))
                .andExpect(model().attributeExists("invoiceAddBindingModel"))
                .andExpect(model().attribute("invoiceAddBindingModel",
                        org.hamcrest.Matchers.hasProperty("totalValue", org.hamcrest.Matchers.comparesEqualTo(BigDecimal.valueOf(20)))));
    }

    @Test
    void testAddConfirm_withValidationErrors_shouldRedirectToAdd() throws Exception {
        Mockito.when(companyService.getSupplierCompany(true)).thenReturn(List.of());
        Mockito.when(companyService.getSupplierCompany(false)).thenReturn(List.of());

        mockMvc.perform(post("/invoice/add")
                        .with(user("test-user").roles("USER"))
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .with(csrf())
                        .param("sender", "")
                        .param("receiver", "")
                        .param("invoiceNumber", "")
                        .param("date", ""))
                .andExpect(redirectedUrl("add"))
                .andExpect(flash().attributeExists("invoiceAddBindingModel"))
                .andExpect(flash().attributeExists("senderCompany"))
                .andExpect(flash().attributeExists("receiverCompanies"))
                .andExpect(flash().attributeExists("org.springframework.validation.BindingResult.invoiceAddBindingModel"));

        Mockito.verify(invoiceService, Mockito.never()).addInvoice(any(), any());
    }

    @Test
    void testAddConfirm_withValidInputAndEmptyCart_shouldRedirectToAll() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("cart", new LinkedHashMap<>());
        session.setAttribute(CART_ITEMS_COUNT, 0);
        session.setAttribute(CART_TOTAL_PRICE, BigDecimal.ZERO);

        CompanyServiceModel senderServiceModel = new CompanyServiceModel();
        senderServiceModel.setId("sender-id");

        CompanyServiceModel receiverServiceModel = new CompanyServiceModel();
        receiverServiceModel.setId("receiver-id");

        InvoiceServiceModel invoiceServiceModel = new InvoiceServiceModel();

        Mockito.when(modelMapper.map(any(), eq(InvoiceServiceModel.class))).thenReturn(invoiceServiceModel);
        Mockito.when(companyService.getCompanyById("sender-id")).thenReturn(senderServiceModel);
        Mockito.when(companyService.getCompanyById("receiver-id")).thenReturn(receiverServiceModel);

        mockMvc.perform(post("/invoice/add")
                        .with(user(principal("test-user", "user-id", false)))
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .with(csrf())
                        .session(session)
                        .param("invoiceNumber", "1001")
                        .param("date", LocalDate.now().toString())
                        .param("sender", "sender-id")
                        .param("receiver", "receiver-id")
                        .param("paymentType", "CASH")
                        .param("totalValue", "1"))
                .andExpect(redirectedUrl("/invoice/all"));

        Mockito.verify(invoiceService).addInvoice(invoiceServiceModel, "test-user");

        assertNull(session.getAttribute("cart"));
        assertNull(session.getAttribute(CART_ITEMS_COUNT));
        assertNull(session.getAttribute(CART_TOTAL_PRICE));
    }

    @Test
    void testAddConfirm_withValidInputAndCartItems_shouldCreateSalesAndRedirectToAll() throws Exception {
        MockHttpSession session = new MockHttpSession();

        Map<String, Integer> cart = new LinkedHashMap<>();
        cart.put("item-id", 3);

        session.setAttribute("cart", cart);
        session.setAttribute(CART_ITEMS_COUNT, 3);
        session.setAttribute(CART_TOTAL_PRICE, BigDecimal.valueOf(30));

        CompanyServiceModel senderServiceModel = new CompanyServiceModel();
        senderServiceModel.setId("sender-id");

        CompanyServiceModel receiverServiceModel = new CompanyServiceModel();
        receiverServiceModel.setId("receiver-id");

        ItemServiceModel itemServiceModel = new ItemServiceModel();
        itemServiceModel.setName("Test item");
        itemServiceModel.setPrice(BigDecimal.TEN);
        itemServiceModel.setVatValue(VatValue.TWENTY);

        InvoiceServiceModel invoiceServiceModel = new InvoiceServiceModel();

        Mockito.when(modelMapper.map(any(), eq(InvoiceServiceModel.class))).thenReturn(invoiceServiceModel);
        Mockito.when(companyService.getCompanyById("sender-id")).thenReturn(senderServiceModel);
        Mockito.when(companyService.getCompanyById("receiver-id")).thenReturn(receiverServiceModel);
        Mockito.when(itemService.getItemById("item-id")).thenReturn(itemServiceModel);

        mockMvc.perform(post("/invoice/add")
                        .with(user(principal("test-user", "user-id", false)))
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .with(csrf())
                        .session(session)
                        .param("invoiceNumber", "1001")
                        .param("date", LocalDate.now().toString())
                        .param("sender", "sender-id")
                        .param("receiver", "receiver-id")
                        .param("paymentType", "CASH")
                        .param("totalValue", "30"))
                .andExpect(redirectedUrl("/invoice/all"));

        ArgumentCaptor<InvoiceServiceModel> invoiceCaptor = ArgumentCaptor.forClass(InvoiceServiceModel.class);

        Mockito.verify(invoiceService).addInvoice(invoiceCaptor.capture(), eq("test-user"));

        InvoiceServiceModel capturedInvoice = invoiceCaptor.getValue();

        assertEquals(senderServiceModel, capturedInvoice.getSender());
        assertEquals(receiverServiceModel, capturedInvoice.getReceiver());
        assertEquals(1, capturedInvoice.getSales().size());

        assertNull(session.getAttribute("cart"));
        assertNull(session.getAttribute(CART_ITEMS_COUNT));
        assertNull(session.getAttribute(CART_TOTAL_PRICE));
    }

    @Test
    void testAll_withAdminUser_shouldReturnAllInvoices() throws Exception {
        InvoiceServiceModel firstServiceModel = new InvoiceServiceModel();
        firstServiceModel.setId("invoice-1");
        firstServiceModel.setInvoiceNumber(1001L);

        InvoiceViewModel firstViewModel = invoiceViewModel(firstServiceModel);

        Mockito.when(invoiceService.getAllInvoices()).thenReturn(List.of(firstServiceModel));
        Mockito.when(modelMapper.map(firstServiceModel, InvoiceViewModel.class)).thenReturn(firstViewModel);

        mockMvc.perform(get("/invoice/all")
                        .with(user(principal("test-admin", "admin-id", true))))
                .andExpect(view().name("invoice/all"))
                .andExpect(model().attributeExists("invoices"))
                .andExpect(model().attributeExists("comparator"));

        Mockito.verify(invoiceService).getAllInvoices();
        Mockito.verify(invoiceService, Mockito.never()).getAllInvoicesByUserId(any());
    }

    @Test
    void testAll_withRegularUser_shouldReturnUserInvoices() throws Exception {
        InvoiceServiceModel firstServiceModel = new InvoiceServiceModel();
        firstServiceModel.setId("invoice-1");
        firstServiceModel.setInvoiceNumber(1001L);

        InvoiceViewModel firstViewModel = invoiceViewModel(firstServiceModel);

        Mockito.when(invoiceService.getAllInvoicesByUserId("user-id")).thenReturn(List.of(firstServiceModel));
        Mockito.when(modelMapper.map(firstServiceModel, InvoiceViewModel.class)).thenReturn(firstViewModel);

        mockMvc.perform(get("/invoice/all")
                        .with(user(principal("test-user", "user-id", false))))
                .andExpect(view().name("invoice/all"))
                .andExpect(model().attributeExists("invoices"))
                .andExpect(model().attributeExists("comparator"));

        Mockito.verify(invoiceService).getAllInvoicesByUserId("user-id");
        Mockito.verify(invoiceService, Mockito.never()).getAllInvoices();
    }

    @Test
    void testSetDisabled_withAdminUser_shouldChangeStatusAndRedirectToAll() throws Exception {
        mockMvc.perform(post("/invoice/set-status/{id}", "invoice-id")
                        .with(user("test-admin").roles("ADMIN"))
                        .with(csrf()))
                .andExpect(redirectedUrl("/invoice/all"));

        Mockito.verify(invoiceService).changeStatus("invoice-id");
    }

    @Test
    void testAddConfirm_withZeroTotal_shouldRejectInput() throws Exception {
        mockMvc.perform(post("/invoice/add")
                        .with(user(principal("test-user", "user-id", false)))
                        .with(csrf())
                        .param("date", LocalDate.now().toString())
                        .param("sender", "sender-id")
                        .param("receiver", "receiver-id")
                        .param("paymentType", "CASH")
                        .param("totalValue", "0"))
                .andExpect(redirectedUrl("add"))
                .andExpect(result -> {
                    BindingResult errors = (BindingResult) result.getFlashMap().get(
                            "org.springframework.validation.BindingResult.invoiceAddBindingModel");
                    assertTrue(errors.hasFieldErrors("totalValue"));
                });

        Mockito.verify(invoiceService, Mockito.never()).addInvoice(any(), any());
    }

    private User principal(String username, String id, boolean admin) {
        User principal = new User();
        principal.setId(id);
        principal.setUsername(username);
        principal.setEnabled(true);
        principal.setAuthorities(admin ? Set.of(new Role("ROLE_USER"), new Role("ROLE_ADMIN"))
                : Set.of(new Role("ROLE_USER")));
        return principal;
    }

    private InvoiceViewModel invoiceViewModel(InvoiceServiceModel serviceModel) {
        InvoiceViewModel viewModel = new InvoiceViewModel();
        viewModel.setId(serviceModel.getId());
        viewModel.setInvoiceNumber(serviceModel.getInvoiceNumber());
        viewModel.setDate(LocalDate.now());
        viewModel.setCreatedOn(LocalDateTime.now());
        viewModel.setTotalValue(BigDecimal.TEN);
        viewModel.setPaymentType(PaymentType.CASH);
        viewModel.setStatusType(StatusType.AWAIT);
        CompanyViewModel company = new CompanyViewModel();
        company.setName("Test company");
        viewModel.setSender(company);
        viewModel.setReceiver(company);
        UserViewModel invoiceUser = new UserViewModel();
        invoiceUser.setUsername("test-user");
        viewModel.setUser(invoiceUser);
        viewModel.setSales(Set.of());
        return viewModel;
    }
}
