package bg.softuni.invoice.web.controller;

import bg.softuni.invoice.model.entity.Log;
import bg.softuni.invoice.repository.LogRepository;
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

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
class LogRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LogRepository logRepository;

    @MockitoBean
    private LogService logService;

    @Test
    void logs_returnsAllLogsAndEmptyList() throws Exception {
        Log log = new Log();
        log.setRequestURI("/item/all");
        log.setMethod("GET");
        Mockito.when(logRepository.findAll()).thenReturn(List.of(log)).thenReturn(List.of());

        mockMvc.perform(get("/api/log").with(user("root").roles("ROOT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].requestURI").value("/item/all"))
                .andExpect(jsonPath("$[0].method").value("GET"));
        mockMvc.perform(get("/api/log").with(user("root").roles("ROOT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        Mockito.verify(logRepository, Mockito.times(2)).findAll();
    }

    @Test
    void log_returnsFoundOrNotFound() throws Exception {
        Log log = new Log();
        log.setRequestURI("/invoice/all");
        log.setMethod("POST");
        Mockito.when(logRepository.findById("found")).thenReturn(Optional.of(log));
        Mockito.when(logRepository.findById("missing")).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/log/found").with(user("root").roles("ROOT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requestURI").value("/invoice/all"))
                .andExpect(jsonPath("$.method").value("POST"));
        mockMvc.perform(get("/api/log/missing").with(user("root").roles("ROOT")))
                .andExpect(status().isNotFound());
        Mockito.verify(logRepository).findById("found");
        Mockito.verify(logRepository).findById("missing");
    }

    @Test
    void endpoints_rejectAnonymousAndNonRootUsers() throws Exception {
        for (String path : List.of("/api/log", "/api/log/id")) {
            mockMvc.perform(get(path)).andExpect(status().is3xxRedirection());
            for (String role : List.of("USER", "ADMIN")) {
                mockMvc.perform(get(path).with(user("test").roles(role)))
                        .andExpect(view().name("error"))
                        .andExpect(model().attribute("message", "Access Denied"));
            }
        }
        Mockito.verifyNoInteractions(logRepository);
    }
}
