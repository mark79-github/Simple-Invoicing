package bg.softuni.invoice.web.controller;

import bg.softuni.invoice.model.entity.Invoice;
import bg.softuni.invoice.model.entity.Role;
import bg.softuni.invoice.model.entity.Sale;
import bg.softuni.invoice.model.entity.User;
import bg.softuni.invoice.repository.InvoiceRepository;
import bg.softuni.invoice.service.LogService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class InvoiceRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private InvoiceRepository invoiceRepository;

    @MockitoBean
    private LogService logService;

    @Test
    void invoices_singleAuthorityReturnsOnlyOwnInvoices() throws Exception {
        User principal = principal("admin", "ROLE_USER");
        Mockito.when(invoiceRepository.findAll()).thenReturn(List.of(invoice("admin", 1), invoice("user", 2)));

        mockMvc.perform(get("/api/invoice").with(user(principal)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].invoiceNumber").value(1));
        Mockito.verify(invoiceRepository).findAll();
    }

    @Test
    void invoices_multipleAuthoritiesReturnsAllInvoices() throws Exception {
        User principal = principal("admin", "ROLE_USER", "ROLE_ADMIN");
        Mockito.when(invoiceRepository.findAll()).thenReturn(List.of(invoice("admin", 1), invoice("user", 2)));

        mockMvc.perform(get("/api/invoice").with(user(principal)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].invoiceNumber").value(1))
                .andExpect(jsonPath("$[1].invoiceNumber").value(2));
        Mockito.verify(invoiceRepository).findAll();
    }

    @Test
    void invoice_existingAndMissing() throws Exception {
        Mockito.when(invoiceRepository.findById("found")).thenReturn(Optional.of(invoice("admin", 42)));
        Mockito.when(invoiceRepository.findById("missing")).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/invoice/found").with(user(principal("admin", "ROLE_USER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.invoiceNumber").value(42));
        mockMvc.perform(get("/api/invoice/missing").with(user(principal("admin", "ROLE_USER"))))
                .andExpect(status().isNotFound());
        Mockito.verify(invoiceRepository).findById("found");
        Mockito.verify(invoiceRepository).findById("missing");
    }

    @Test
    void sales_existingEmptyAndMissing() throws Exception {
        Invoice withSales = invoice("admin", 1);
        Sale sale = new Sale();
        sale.setName("Product");
        sale.setQuantity(3);
        withSales.setSales(Set.of(sale));
        Mockito.when(invoiceRepository.findById("found")).thenReturn(Optional.of(withSales));
        Mockito.when(invoiceRepository.findById("empty")).thenReturn(Optional.of(invoice("admin", 2)));
        Mockito.when(invoiceRepository.findById("missing")).thenReturn(Optional.empty());
        Invoice nullSales = invoice("admin", 3);
        nullSales.setSales(null);
        Mockito.when(invoiceRepository.findById("null-sales")).thenReturn(Optional.of(nullSales));

        User principal = principal("admin", "ROLE_USER");
        mockMvc.perform(get("/api/invoice/found/sales").with(user(principal)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Product"))
                .andExpect(jsonPath("$[0].quantity").value(3));
        mockMvc.perform(get("/api/invoice/empty/sales").with(user(principal)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mockMvc.perform(get("/api/invoice/missing/sales").with(user(principal)))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/invoice/null-sales/sales").with(user(principal)))
                .andExpect(status().isNotFound());
    }

    @Test
    void endpoints_requireAuthentication() throws Exception {
        for (String path : List.of("/api/invoice", "/api/invoice/id", "/api/invoice/id/sales")) {
            mockMvc.perform(get(path)).andExpect(status().is3xxRedirection());
        }
        Mockito.verifyNoInteractions(invoiceRepository);
    }

    private User principal(String username, String... authorities) {
        User user = new User();
        user.setUsername(username);
        user.setEnabled(true);
        user.setAuthorities(java.util.Arrays.stream(authorities).map(Role::new).collect(Collectors.toSet()));
        return user;
    }

    private Invoice invoice(String username, long number) {
        Invoice invoice = new Invoice();
        invoice.setUser(principal(username, "ROLE_USER"));
        invoice.setInvoiceNumber(number);
        return invoice;
    }
}