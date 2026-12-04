/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package filter;

import io.jsonwebtoken.Claims;
import java.io.IOException;
import java.io.PrintWriter;
import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import util.JwtUtil;

/**
 *
 * @author torre
 */
@WebFilter(filterName = "JwtAuthFilter", urlPatterns = {"/api/*"})
public class JwtAuthFilter implements Filter {
    
    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
    }
    
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;

        String uri = req.getRequestURI();
        String contextPath = req.getContextPath();
        String metodo = req.getMethod();

        //Permite las peticiones de verificacion del navegador (CORS)
        if ("OPTIONS".equalsIgnoreCase(metodo)) {
            chain.doFilter(request, response);
            return;
        }

        //Rutas publicas para iniciar sesion o registrarse
        if (uri.startsWith(contextPath + "/api/auth/")) {
            chain.doFilter(request, response);
            return;
        }

        //Permite ver el catalogo y categorías sin haber iniciado sesion (solo GET)
        boolean esConsultaPublica = "GET".equalsIgnoreCase(metodo)
                && (uri.startsWith(contextPath + "/api/laptops")
                    || uri.startsWith(contextPath + "/api/categorias"));

        if (esConsultaPublica) {
            chain.doFilter(request, response);
            return;
        }

        //Exige token para las rutas privadas
        String authHeader = req.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            enviarErrorJson(res, HttpServletResponse.SC_UNAUTHORIZED,
                    "Acceso denegado: falta el token de autorización.");
            return;
        }

        //quita la palabra "Bearer " para quedarse solo con el token
        String token = authHeader.substring(7).trim();
        
        //valida el token
        try {
            Claims claims = JwtUtil.validarToken(token);

            //Adjunta los datos del cliente a la peticion para que los Servlets API los lean
            req.setAttribute("usuarioId", claims.get("usuarioId", Integer.class));
            req.setAttribute("correo", claims.getSubject());
            req.setAttribute("rolId", claims.get("rolId", Integer.class));

            chain.doFilter(request, response);
        //responde con json si algo falla
        } catch (Exception e) {
            enviarErrorJson(res, HttpServletResponse.SC_UNAUTHORIZED,
                    "Token inválido o expirado. Inicia sesión nuevamente.");
        }
    }
    
    private void enviarErrorJson(HttpServletResponse res, int status, String mensaje) throws IOException {
        res.setStatus(status);
        res.setContentType("application/json;charset=UTF-8");
        try (PrintWriter out = res.getWriter()) {
            out.print("{\"ok\":false,\"mensaje\":\"" + mensaje + "\"}");
        }
    }
    
    @Override
    public void destroy() {
    }
    
}
