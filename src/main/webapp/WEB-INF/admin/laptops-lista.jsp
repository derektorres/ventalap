<%-- 
    Document   : laptops-lista
    Created on : 3 dic. 2026, 01:36:40
    Author     : torre
--%>

<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core"%>
<%@taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt"%>
<!DOCTYPE html>
<html lang="es-MX">
    <head>
        <meta charset="UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <meta name="description" content="Inventario de laptops">
        <meta name="robots" content="noindex, nofollow">
        <meta name="author" content="Equipo VentaLap">
        <title>VentaLap Admin | Laptops</title>
        <link rel="icon" href="${pageContext.request.contextPath}/assets/img/logolaptop.png" type="image/png">
        <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/theme.css">
        <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/base.css">
        <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/layout.css">
        <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/module.css">
        <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/state.css">
    </head>
    <body>
        <%@include file="/WEB-INF/admin/fragments/header.jspf"%>
        <main id="contenido" class="l-admin">
            <h1>Inventario de laptops</h1>
            <c:if test="${not empty mensajeExito}">
                <p class="aviso aviso--exito" role="status"><c:out value="${mensajeExito}"/></p>
            </c:if>
            <c:if test="${not empty mensajeError}">
                <p class="aviso aviso--error" role="alert"><c:out value="${mensajeError}"/></p>
            </c:if>
            <form method="get" action="${pageContext.request.contextPath}/admin/laptops" class="formulario formulario--linea" role="search" aria-label="Buscar laptops">
                <label for="buscar">Marca o modelo
                    <input type="search" id="buscar" name="q" value="<c:out value='${param.q}'/>">
                </label>
                <label for="categoria">Categoría
                    <select id="categoria" name="categoria">
                        <option value="">Todas</option>
                        <c:forEach items="${categorias}" var="cat">
                            <option value="${cat.id}" ${param.categoria eq cat.id ? 'selected' : ''}><c:out value="${cat.nombre}"/></option>
                        </c:forEach>
                    </select>
                </label>
                <button type="submit" class="btn">Buscar</button>
                <a class="btn btn--secundario" href="${pageContext.request.contextPath}/admin/laptops?accion=nuevo">Registrar laptop</a>
            </form>

            <section class="tabla-scroll" tabindex="0" aria-label="Tabla de laptops">
                <table class="tabla">
                    <caption>Laptops registradas</caption>
                    <thead>
                        <tr>
                            <th scope="col">Imagen</th>
                            <th scope="col">Equipo</th>
                            <th scope="col">Especificaciones</th>
                            <th scope="col">Condición</th>
                            <th scope="col">Precio</th>
                            <th scope="col">Stock</th>
                            <th scope="col">Estado</th>
                            <th scope="col">Acciones</th>
                        </tr>
                    </thead>
                    <tbody>
                        <c:forEach items="${laptops}" var="l">
                            <tr>
                                <td>
                                    <c:if test="${not empty l.imagenUrl}">
                                        <img src="${pageContext.request.contextPath}/${l.imagenUrl}" alt="Foto de <c:out value='${l.marca} ${l.modelo}'/>" loading="lazy">
                                    </c:if>
                                </td>
                                <th scope="row"><c:out value="${l.marca}"/> <c:out value="${l.modelo}"/></th>
                                <td><c:out value="${l.procesador}"/>, ${l.ramGb} GB RAM, ${l.almacenamientoGb} GB, ${l.pantallaPulgadas}"</td>
                                <td><c:out value="${l.condicion}"/></td>
                                <td><fmt:formatNumber value="${l.precio}" type="currency"/></td>
                                <td>${l.stock}</td>
                                <td><span class="insignia ${l.disponible ? 'insignia--exito' : 'insignia--error'}">${l.disponible ? 'Disponible' : 'No disponible'}</span></td>
                                <td>
                                    <form method="post" action="${pageContext.request.contextPath}/admin/laptops" class="acciones">
                                        <input type="hidden" name="id" value="${l.id}">
                                        <a class="btn btn--secundario btn--chico" href="${pageContext.request.contextPath}/admin/laptops?accion=editar&amp;id=${l.id}">Editar</a>
                                        <button type="submit" name="accion" value="eliminar" class="btn btn--peligro btn--chico">Eliminar</button>
                                    </form>
                                </td>
                            </tr>
                        </c:forEach>
                        <c:if test="${empty laptops}">
                            <tr>
                                <td colspan="8">No hay laptops registradas con esos criterios.</td>
                            </tr>
                        </c:if>
                    </tbody>
                </table>
            </section>
        </main>
        <%@include file="/WEB-INF/admin/fragments/footer.jspf"%>
    </body>
</html>
