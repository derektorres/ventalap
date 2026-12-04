<%-- 
    Document   : categorias
    Created on : 3 dic. 2026, 01:36:15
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
        <meta name="description" content="Gestión de categorías">
        <meta name="robots" content="noindex, nofollow">
        <meta name="author" content="Equipo VentaLap">
        <title>VentaLap Admin | Categorías</title>
        <link rel="icon" href="${pageContext.request.contextPath}/assets/img/logolaptop.png" type="image/png">
        <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/theme.css">
        <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/base.css">
        <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/layout.css">
        <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/module.css">
        <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/state.css">
    </head>
    <body>
        <%@include file="/WEB-INF/admin/fragments/header.jspf"%>
        <main id="contenido" class="l-admin l-admin--dos-columnas">
            <h1>Categorías</h1>
            <section aria-labelledby="titulo-form-cat">
                <h2 id="titulo-form-cat">${empty categoriaEditar ? 'Nueva categoría' : 'Editar categoría'}</h2>
                <c:if test="${not empty mensajeExito}">
                    <p class="aviso aviso--exito" role="status"><c:out value="${mensajeExito}"/></p>
                </c:if>
                <c:if test="${not empty mensajeError}">
                    <p class="aviso aviso--error" role="alert"><c:out value="${mensajeError}"/></p>
                </c:if>
                <form method="post" action="${pageContext.request.contextPath}/admin/categorias" class="formulario">
                    <input type="hidden" name="accion" value="guardar">
                    <input type="hidden" name="id" value="${categoriaEditar.id}">
                    <fieldset>
                        <legend class="visually-hidden">Datos de la categoría</legend>
                        <label for="nombre">Nombre <abbr title="obligatorio">*</abbr>
                            <input type="text" id="nombre" name="nombre" required maxlength="50" value="<c:out value='${categoriaEditar.nombre}'/>">
                        </label>
                        <label for="descripcion">Descripción
                            <textarea id="descripcion" name="descripcion" rows="3" maxlength="200"><c:out value="${categoriaEditar.descripcion}"/></textarea>
                        </label>
                        <label><input type="checkbox" name="activa" value="true" ${empty categoriaEditar or categoriaEditar.activa ? 'checked' : ''}> Categoría activa</label>
                        <p class="acciones">
                            <button type="submit" class="btn">Guardar</button>
                            <a class="btn btn--secundario" href="${pageContext.request.contextPath}/admin/categorias">Cancelar</a>
                        </p>
                    </fieldset>
                </form>
            </section>

            <section class="tabla-scroll" tabindex="0" aria-label="Tabla de categorías">
                <table class="tabla">
                    <caption>Categorías registradas</caption>
                    <thead>
                        <tr>
                            <th scope="col">Nombre</th>
                            <th scope="col">Descripción</th>
                            <th scope="col">Estado</th>
                            <th scope="col">Acciones</th>
                        </tr>
                    </thead>
                    <tbody>
                        <c:forEach items="${categorias}" var="cat">
                            <tr>
                                <th scope="row"><c:out value="${cat.nombre}"/></th>
                                <td><c:out value="${cat.descripcion}"/></td>
                                <td><span class="insignia ${cat.activa ? 'insignia--exito' : 'insignia--error'}">${cat.activa ? 'Activa' : 'Inactiva'}</span></td>
                                <td>
                                    <form method="post" action="${pageContext.request.contextPath}/admin/categorias" class="acciones">
                                        <input type="hidden" name="id" value="${cat.id}">
                                        <a class="btn btn--secundario btn--chico" href="${pageContext.request.contextPath}/admin/categorias?accion=editar&amp;id=${cat.id}">Editar</a>
                                        <button type="submit" name="accion" value="eliminar" class="btn btn--peligro btn--chico">Eliminar</button>
                                    </form>
                                </td>
                            </tr>
                        </c:forEach>
                        <c:if test="${empty categorias}">
                            <tr>
                                <td colspan="4">Aún no hay categorías registradas.</td>
                            </tr>
                        </c:if>
                    </tbody>
                </table>
            </section>
        </main>
        <%@include file="/WEB-INF/admin/fragments/footer.jspf"%>
    </body>
</html>
