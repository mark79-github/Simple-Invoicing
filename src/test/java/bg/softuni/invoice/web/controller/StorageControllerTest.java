package bg.softuni.invoice.web.controller;

import bg.softuni.invoice.model.service.ItemServiceModel;
import bg.softuni.invoice.model.view.ItemViewModel;
import bg.softuni.invoice.service.ItemService;
import bg.softuni.invoice.service.LogService;
import bg.softuni.invoice.service.UserService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static bg.softuni.invoice.constant.GlobalConstants.CART_ITEMS_COUNT;
import static bg.softuni.invoice.constant.GlobalConstants.CART_TOTAL_PRICE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
class StorageControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ItemService itemService;

    @MockitoBean
    private ModelMapper modelMapper;

    @MockitoBean
    private LogService logService;

    @MockitoBean
    private UserService userService;

    @Test
    void addItem_createsCartAndAccumulatesExistingQuantity() throws Exception {
        MockHttpSession session = new MockHttpSession();
        ItemServiceModel item = new ItemServiceModel();
        item.setId("item-1");
        Mockito.when(itemService.getItemById("item-1")).thenReturn(item);

        mockMvc.perform(post("/storage/add-item/{id}", "item-1").with(user("test-user")).with(csrf())
                        .session(session)
                        .param("quantity", "2"))
                .andExpect(redirectedUrl("/item/all"));
        assertEquals(Map.of("item-1", 2), session.getAttribute("cart"));
        assertEquals(1, session.getAttribute(CART_ITEMS_COUNT));

        mockMvc.perform(post("/storage/add-item/{id}", "item-1").with(user("test-user")).with(csrf())
                        .session(session)
                        .param("quantity", "3"))
                .andExpect(redirectedUrl("/item/all"));
        assertEquals(Map.of("item-1", 5), session.getAttribute("cart"));
        assertEquals(1, session.getAttribute(CART_ITEMS_COUNT));
    }

    @Test
    void addItem_addsDistinctItemToExistingCart() throws Exception {
        MockHttpSession session = new MockHttpSession();
        LinkedHashMap<String, Integer> cart = new LinkedHashMap<>();
        cart.put("item-1", 2);
        session.setAttribute("cart", cart);
        ItemServiceModel item = new ItemServiceModel();
        item.setId("item-2");
        Mockito.when(itemService.getItemById("item-2")).thenReturn(item);

        mockMvc.perform(post("/storage/add-item/{id}", "item-2").with(user("test-user")).with(csrf())
                        .session(session)
                        .param("quantity", "4"))
                .andExpect(redirectedUrl("/item/all"));

        assertEquals(Map.of("item-1", 2, "item-2", 4), session.getAttribute("cart"));
        assertEquals(2, session.getAttribute(CART_ITEMS_COUNT));
    }

    @Test
    void details_initializesEmptyCartAndDefaultAttributes() throws Exception {
        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(get("/storage/details").with(user("test-user"))
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(view().name("storage/details"))
                .andExpect(model().attribute("cart", List.of()))
                .andExpect(model().attribute("cartItemsCount", 0))
                .andExpect(model().attribute(CART_TOTAL_PRICE, BigDecimal.ZERO));
        assertEquals(Map.of(), session.getAttribute("cart"));
        assertEquals(BigDecimal.ZERO, session.getAttribute(CART_TOTAL_PRICE));
        Mockito.verifyNoInteractions(itemService);
    }

    @Test
    void details_existingEmptyCartRecalculatesStaleTotal() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("cart", new LinkedHashMap<String, Integer>());
        session.setAttribute(CART_TOTAL_PRICE, BigDecimal.TEN);

        mockMvc.perform(get("/storage/details").with(user("test-user"))
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(model().attribute("cart", List.of()))
                .andExpect(model().attribute(CART_TOTAL_PRICE, BigDecimal.ZERO));

        assertEquals(BigDecimal.ZERO, session.getAttribute(CART_TOTAL_PRICE));
        Mockito.verifyNoInteractions(itemService, modelMapper);
    }

    @Test
    void details_mapsItemsAndRecalculatesTotal() throws Exception {
        MockHttpSession session = new MockHttpSession();
        LinkedHashMap<String, Integer> cart = new LinkedHashMap<>();
        cart.put("item-1", 2);
        cart.put("item-2", 3);
        session.setAttribute("cart", cart);
        session.setAttribute(CART_ITEMS_COUNT, 2);
        session.setAttribute(CART_TOTAL_PRICE, BigDecimal.ONE);

        ItemServiceModel first = new ItemServiceModel();
        ItemServiceModel second = new ItemServiceModel();
        ItemViewModel firstView = itemView("item-1", "First", "10.00", 2);
        ItemViewModel secondView = itemView("item-2", "Second", "2.50", 3);
        Mockito.when(itemService.getItemById("item-1")).thenReturn(first);
        Mockito.when(itemService.getItemById("item-2")).thenReturn(second);
        Mockito.when(modelMapper.map(first, ItemViewModel.class)).thenReturn(firstView);
        Mockito.when(modelMapper.map(second, ItemViewModel.class)).thenReturn(secondView);

        mockMvc.perform(get("/storage/details").with(user("test-user"))
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(view().name("storage/details"))
                .andExpect(model().attribute("cart", List.of(firstView, secondView)))
                .andExpect(model().attribute("cartItemsCount", 2))
                .andExpect(model().attribute(CART_TOTAL_PRICE, new BigDecimal("27.50")));
        assertEquals(2, first.getQuantity());
        assertEquals(3, second.getQuantity());
        assertEquals(new BigDecimal("27.50"), session.getAttribute(CART_TOTAL_PRICE));
    }

    @Test
    void removeItem_updatesCartAndCount() throws Exception {
        MockHttpSession session = new MockHttpSession();
        LinkedHashMap<String, Integer> cart = new LinkedHashMap<>();
        cart.put("item-1", 2);
        cart.put("item-2", 3);
        session.setAttribute("cart", cart);
        session.setAttribute(CART_ITEMS_COUNT, 2);

        mockMvc.perform(post("/storage/remove-item/{id}", "item-1").with(user("test-user")).with(csrf())
                        .session(session))
                .andExpect(redirectedUrl("/storage/details"));
        assertEquals(Map.of("item-2", 3), session.getAttribute("cart"));
        assertEquals(1, session.getAttribute(CART_ITEMS_COUNT));
    }

    @Test
    void removeItem_unknownIdPreservesCartAndUpdatesCount() throws Exception {
        MockHttpSession session = new MockHttpSession();
        LinkedHashMap<String, Integer> cart = new LinkedHashMap<>();
        cart.put("item-1", 2);
        session.setAttribute("cart", cart);
        session.setAttribute(CART_ITEMS_COUNT, 99);

        mockMvc.perform(post("/storage/remove-item/{id}", "missing").with(user("test-user")).with(csrf())
                        .session(session))
                .andExpect(redirectedUrl("/storage/details"));

        assertEquals(Map.of("item-1", 2), session.getAttribute("cart"));
        assertEquals(1, session.getAttribute(CART_ITEMS_COUNT));
    }

    @Test
    void modelAttributes_returnSessionValuesOrDefaults() {
        StorageController controller = new StorageController(modelMapper, itemService);
        MockHttpSession session = new MockHttpSession();

        assertEquals(0, controller.getCartData(session));
        assertEquals(BigDecimal.ZERO, controller.getTotalValue(session));

        session.setAttribute(CART_ITEMS_COUNT, 3);
        session.setAttribute(CART_TOTAL_PRICE, new BigDecimal("42.50"));
        assertEquals(3, controller.getCartData(session));
        assertEquals(new BigDecimal("42.50"), controller.getTotalValue(session));
    }

    @Test
    void postEndpoints_requireCsrf() throws Exception {
        mockMvc.perform(post("/storage/add-item/{id}", "item-1").with(user("test-user"))
                        .param("quantity", "1"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/storage/remove-item/{id}", "item-1").with(user("test-user")))
                .andExpect(status().isForbidden());
        Mockito.verifyNoInteractions(itemService);
    }

    @Test
    void endpoints_requireAuthentication() throws Exception {
        mockMvc.perform(get("/storage/details")).andExpect(status().is3xxRedirection());
        mockMvc.perform(post("/storage/add-item/{id}", "item-1").with(csrf()).param("quantity", "1"))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(post("/storage/remove-item/{id}", "item-1").with(csrf()))
                .andExpect(status().is3xxRedirection());
        Mockito.verifyNoInteractions(itemService);
    }

    private ItemViewModel itemView(String id, String name, String price, int quantity) {
        ItemViewModel item = new ItemViewModel();
        item.setId(id);
        item.setName(name);
        item.setPrice(new BigDecimal(price));
        item.setQuantity(quantity);
        return item;
    }
}
