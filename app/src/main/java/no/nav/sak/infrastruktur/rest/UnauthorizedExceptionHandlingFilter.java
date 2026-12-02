package no.nav.sak.infrastruktur.rest;

import jakarta.annotation.Priority;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.ws.rs.Priorities;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;

import static org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR;
import static org.springframework.http.HttpStatus.UNAUTHORIZED;

@Component
@Priority(Priorities.AUTHENTICATION - 1)
@Slf4j
public class UnauthorizedExceptionHandlingFilter implements Filter {

	private static final JsonMapper JSON_MAPPER = JsonMapper.builder()
			.enable(SerializationFeature.WRAP_ROOT_VALUE)
			.build();

	@Override
	public void doFilter(ServletRequest servletRequest, ServletResponse servletResponse, FilterChain filterChain) throws IOException, ServletException {
		try {
			filterChain.doFilter(servletRequest, servletResponse);
		} catch (UnauthorizedException unauthorizedException) {
			if (servletResponse instanceof HttpServletResponse httpServletResponse) {
				httpServletResponse.setStatus(UNAUTHORIZED.value());
				String s = JSON_MAPPER.writeValueAsString(unauthorizedException.getErrorResponse());
				httpServletResponse.getWriter().write(s);

				String path = servletRequest instanceof HttpServletRequest httpServletRequest ? httpServletRequest.getRequestURI() : "<unknown path>";
				log.warn("sak request unauthorized path={} uuid={}", path, unauthorizedException.getUuid(), unauthorizedException);
			} else {
				log.error("sak request unauthorized (not http request)", unauthorizedException);
			}
		} catch (SakRuntimeException exception) {
			String path = servletRequest instanceof HttpServletRequest httpServletRequest ? httpServletRequest.getRequestURI() : "<unknown path>";
			log.error("sak encountered an unexpected exception when handling request path={} uuid={}",
					path, exception.getUuid(), exception);
			if (servletResponse instanceof HttpServletResponse httpServletResponse) {
				httpServletResponse.setStatus(INTERNAL_SERVER_ERROR.value());
			}
		} catch (RuntimeException unexpectedRuntimeException)  {
			String path = servletRequest instanceof HttpServletRequest httpServletRequest ? httpServletRequest.getRequestURI() : "<unknown path>";
			log.error("sak encountered an unexpected exception when handling request @ {}", path, unexpectedRuntimeException);
			if (servletResponse instanceof HttpServletResponse httpServletResponse) {
				httpServletResponse.setStatus(INTERNAL_SERVER_ERROR.value());
			}
		}

	}
}
