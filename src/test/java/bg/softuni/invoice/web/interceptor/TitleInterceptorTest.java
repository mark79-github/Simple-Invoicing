package bg.softuni.invoice.web.interceptor;

import bg.softuni.invoice.web.annotation.PageTitle;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.ModelAndView;

import static bg.softuni.invoice.constant.GlobalConstants.APP_TITLE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TitleInterceptorTest {

    private static final String EXAMPLE_VIEW = "exampleView";
    private static final String REDIRECT_HOME_VIEW = "redirect:/home";

    @Test
    void postHandle_withPageTitleAnnotation_addsTitleToModel() {
        HttpServletRequest request = createMockRequest();
        HttpServletResponse response = createMockResponse();
        ModelAndView modelAndView = createModelAndView(EXAMPLE_VIEW);

        PageTitle pageTitleAnnotation = mock(PageTitle.class);
        when(pageTitleAnnotation.value()).thenReturn("testTitle");
        HandlerMethod handlerMethod = createMockHandlerMethodWithAnnotation(pageTitleAnnotation);

        TitleInterceptor interceptor = new TitleInterceptor();
        interceptor.postHandle(request, response, handlerMethod, modelAndView);

        assertThat(modelAndView.getModel()).containsEntry("title", APP_TITLE + " : Testtitle");
    }

    @Test
    void postHandle_withoutPageTitleAnnotation_doesNotAddTitleToModel() {
        HttpServletRequest request = createMockRequest();
        HttpServletResponse response = createMockResponse();
        ModelAndView modelAndView = createModelAndView(EXAMPLE_VIEW);

        HandlerMethod handlerMethod = createMockHandlerMethodWithAnnotation(null);

        TitleInterceptor interceptor = new TitleInterceptor();
        interceptor.postHandle(request, response, handlerMethod, modelAndView);

        assertThat(modelAndView.getModel()).doesNotContainKey("title");
    }

    @Test
    void postHandle_withRedirectView_doesNotAddTitleToModel() {
        HttpServletRequest request = createMockRequest();
        HttpServletResponse response = createMockResponse();
        ModelAndView modelAndView = createModelAndView(REDIRECT_HOME_VIEW);

        HandlerMethod handlerMethod = mock(HandlerMethod.class);

        TitleInterceptor interceptor = new TitleInterceptor();
        interceptor.postHandle(request, response, handlerMethod, modelAndView);

        assertThat(modelAndView.getModel()).doesNotContainKey("title");
    }

    @Test
    void postHandle_withNullViewName_doesNotAddTitleToModel() {
        HttpServletRequest request = createMockRequest();
        HttpServletResponse response = createMockResponse();

        ModelAndView modelAndView = new ModelAndView();
        modelAndView.setViewName(null);
        HandlerMethod handlerMethod = mock(HandlerMethod.class);

        TitleInterceptor interceptor = new TitleInterceptor();
        interceptor.postHandle(request, response, handlerMethod, modelAndView);

        assertThat(modelAndView.getModel()).doesNotContainKey("title");
    }

    @Test
    void postHandle_withNullModelAndView_doesNotThrowException() {
        HttpServletRequest request = createMockRequest();
        HttpServletResponse response = createMockResponse();

        HandlerMethod handlerMethod = mock(HandlerMethod.class);

        TitleInterceptor interceptor = new TitleInterceptor();

        assertDoesNotThrow(() -> interceptor.postHandle(request, response, handlerMethod, null));
        verifyNoInteractions(request, response, handlerMethod);
    }

    @Test
    void postHandle_withNonNullModelAndViewWithoutView_doesNotAddTitle() {
        HttpServletRequest request = createMockRequest();
        HttpServletResponse response = createMockResponse();

        ModelAndView modelAndView = mock(ModelAndView.class);
        when(modelAndView.hasView()).thenReturn(false);
        HandlerMethod handlerMethod = mock(HandlerMethod.class);

        TitleInterceptor interceptor = new TitleInterceptor();
        interceptor.postHandle(request, response, handlerMethod, modelAndView);

        verify(modelAndView, never()).addObject(eq("title"), any());
    }


    private HttpServletRequest createMockRequest() {
        return mock(HttpServletRequest.class);
    }

    private HttpServletResponse createMockResponse() {
        return mock(HttpServletResponse.class);
    }

    private ModelAndView createModelAndView(String viewName) {
        return new ModelAndView(viewName);
    }

    private HandlerMethod createMockHandlerMethodWithAnnotation(PageTitle annotation) {
        HandlerMethod handlerMethod = mock(HandlerMethod.class);
        when(handlerMethod.getMethodAnnotation(PageTitle.class)).thenReturn(annotation);
        return handlerMethod;
    }
}
