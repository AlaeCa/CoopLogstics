package com.cooplogistics.ordercoop.security;
import com.cooplogistics.ordercoop.exception.ApiException;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import java.io.IOException;
import java.util.regex.Pattern;

/** Resolves trusted membership on every application request; IDs in URLs remain untrusted selectors. */
@Component @Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class CooperativeContextFilter implements Filter {
    private static final Pattern ORDER=Pattern.compile("^/api/commandes/([1-9][0-9]*)(?:/.*)?$");
    private static final Pattern PARCEL=Pattern.compile("^/api/colis/([1-9][0-9]*)(?:/.*)?$");
    private final CooperativePrincipalResolver principals;
    private final com.cooplogistics.ordercoop.repository.CommandeRepository commandes;
    public CooperativeContextFilter(CooperativePrincipalResolver principals, com.cooplogistics.ordercoop.repository.CommandeRepository commandes) {
        this.principals=principals;this.commandes=commandes;
    }
    @Override public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain) throws IOException,ServletException {
        if (!(req instanceof HttpServletRequest request) || !(res instanceof HttpServletResponse response)) { chain.doFilter(req,res); return; }
        try {
            String path=request.getRequestURI().substring(request.getContextPath().length());
            if(path.startsWith("/api/")) {
                var auth=org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
                CurrentMember member=principals.resolve(auth);
                Long owner=null;
                var order=ORDER.matcher(path); var parcel=PARCEL.matcher(path);
                if(order.matches()) owner=commandes.findCooperativeIdById(Long.valueOf(order.group(1))).orElse(null);
                else if(parcel.matches()) owner=commandes.findCooperativeIdByColisId(Long.valueOf(parcel.group(1))).orElse(null);
                if(owner!=null && !member.hasRole("PLATEFORME_ADMIN")
                        && (member.cooperativeId()==null || !member.cooperativeId().equals(owner)))
                    throw new ApiException(HttpStatus.NOT_FOUND,"Ressource introuvable");
                if(path.equals("/api/cooperatives") && member.hasRole("ADMIN_COOP") && !member.isMachine() && !member.hasRole("PLATEFORME_ADMIN"))
                    throw new ApiException(HttpStatus.FORBIDDEN,"Un administrateur de cooperative doit consulter sa ressource par identifiant");
                if(path.startsWith("/api/adresses") && !member.hasRole("ADMIN_COOP") && !member.isMachine() && !member.hasRole("PLATEFORME_ADMIN"))
                    throw new ApiException(HttpStatus.FORBIDDEN,"Adresse partagee : role administrateur requis");
                if(owner==null && (order.matches() || parcel.matches())) throw new ApiException(HttpStatus.NOT_FOUND,"Ressource introuvable");
                if(order.matches() && request.getMethod().equals("GET") && !member.hasRole("MEMBRE_COOP") && !member.hasRole("ADMIN_COOP") && !member.hasRole("PLATEFORME_ADMIN") && !member.isMachine())
                    throw new ApiException(HttpStatus.FORBIDDEN,"Role insuffisant");
                if(order.matches() && request.getMethod().equals("PATCH") && !member.hasRole("ADMIN_COOP") && !member.hasRole("PLATEFORME_ADMIN"))
                    throw new ApiException(HttpStatus.FORBIDDEN,"Role insuffisant");
                if(path.equals("/api/cooperatives") && request.getMethod().equals("POST") && !member.hasRole("PLATEFORME_ADMIN"))
                    throw new ApiException(HttpStatus.FORBIDDEN,"Role insuffisant");
                if(path.matches("^/api/cooperatives/[1-9][0-9]*$") && request.getMethod().equals("PUT")
                        && !member.hasRole("PLATEFORME_ADMIN") && !member.hasRole("ADMIN_COOP"))
                    throw new ApiException(HttpStatus.FORBIDDEN,"Role insuffisant");
                if(path.equals("/api/commandes") && request.getMethod().equals("POST") && !member.hasRole("MEMBRE_COOP") && !member.hasRole("ADMIN_COOP") && !member.hasRole("PLATEFORME_ADMIN"))
                    throw new ApiException(HttpStatus.FORBIDDEN,"Role insuffisant");
                if(path.equals("/api/cooperatives") && request.getMethod().equals("POST") && !member.hasRole("PLATEFORME_ADMIN") && !member.isMachine())
                    throw new ApiException(HttpStatus.FORBIDDEN,"Role insuffisant");
                if(path.matches("^/api/cooperatives/[1-9][0-9]*$") && request.getMethod().equals("PUT")
                        && !member.hasRole("PLATEFORME_ADMIN") && !member.hasRole("ADMIN_COOP"))
                    throw new ApiException(HttpStatus.FORBIDDEN,"Role insuffisant");
                if(parcel.matches() && !request.getMethod().equals("GET"))
                    throw new ApiException(HttpStatus.METHOD_NOT_ALLOWED,"Methode non autorisee");
                request.setAttribute(CurrentMember.class.getName(),member);
                request.setAttribute("authenticatedCooperativeId",member.cooperativeId());
            }
            chain.doFilter(req,res);
        } catch(ApiException e) {
            response.setStatus(e.status().value()); response.setContentType("application/problem+json");
            response.getWriter().write("{\"type\":\"about:blank\",\"title\":\""+e.status().getReasonPhrase()+"\",\"status\":"+e.status().value()+",\"detail\":\""+e.getMessage()+"\"}");
        }
    }
}
