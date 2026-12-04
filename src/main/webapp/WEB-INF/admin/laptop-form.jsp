<%-- 
    Document   : laptop-form
    Created on : 3 dic. 2026, 01:37:08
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
        <meta name="description" content="Alta y edición de laptops">
        <meta name="robots" content="noindex, nofollow">
        <meta name="author" content="Equipo VentaLap">
        <title>VentaLap Admin | Laptop</title>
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
            <h1>${empty laptop.id or laptop.id eq 0 ? 'Registrar laptop' : 'Editar laptop'}</h1>
            <p>Los campos marcados con <abbr title="obligatorio">*</abbr> son obligatorios.</p>
            <c:if test="${not empty mensajeExito}">
                <p class="aviso aviso--exito" role="status"><c:out value="${mensajeExito}"/></p>
            </c:if>
            <c:if test="${not empty mensajeError}">
                <p class="aviso aviso--error" role="alert"><c:out value="${mensajeError}"/></p>
            </c:if>
            <form method="post" action="${pageContext.request.contextPath}/admin/laptops" enctype="multipart/form-data" class="formulario formulario--doble">
                <input type="hidden" name="accion" value="guardar">
                <input type="hidden" name="id" value="${laptop.id}">
                <input type="hidden" name="imagenActual" value="<c:out value='${laptop.imagenUrl}'/>">
                <fieldset>
                    <legend>Datos del equipo</legend>
                    <label for="marca">Marca <abbr title="obligatorio">*</abbr>
                        <input type="text" id="marca" name="marca" required maxlength="50" value="<c:out value='${laptop.marca}'/>">
                    </label>
                    <label for="modelo">Modelo <abbr title="obligatorio">*</abbr>
                        <input type="text" id="modelo" name="modelo" required maxlength="100" value="<c:out value='${laptop.modelo}'/>">
                    </label>
                    <label for="categoriaId">Categoría <abbr title="obligatorio">*</abbr>
                        <select id="categoriaId" name="categoriaId" required>
                            <option value="">Selecciona una categoría</option>
                            <c:forEach items="${categorias}" var="cat">
                                <option value="${cat.id}" ${cat.id eq laptop.categoriaId ? 'selected' : ''}><c:out value="${cat.nombre}"/></option>
                            </c:forEach>
                        </select>
                    </label>
                    <label for="procesador">Procesador <abbr title="obligatorio">*</abbr>
                        <input type="text" id="procesador" name="procesador" required maxlength="80" value="<c:out value='${laptop.procesador}'/>">
                    </label>
                    <label for="ramGb">Memoria RAM <abbr title="obligatorio">*</abbr>
                        <select id="ramGb" name="ramGb" required>
                            <option value="">Selecciona</option>
                            <c:forEach items="${[4, 8, 16, 32, 64]}" var="gb">
                                <option value="${gb}" ${gb eq laptop.ramGb ? 'selected' : ''}>${gb} GB</option>
                            </c:forEach>
                        </select>
                    </label>
                    <label for="almacenamientoGb">Almacenamiento (GB) <abbr title="obligatorio">*</abbr>
                        <input type="number" id="almacenamientoGb" name="almacenamientoGb" required min="32" max="8000" step="32" value="${laptop.almacenamientoGb}">
                    </label>
                    <label for="pantallaPulgadas">Pantalla (pulgadas) <abbr title="obligatorio">*</abbr>
                        <input type="number" id="pantallaPulgadas" name="pantallaPulgadas" required min="10" max="20" step="0.1" value="${laptop.pantallaPulgadas}">
                    </label>
                    <label for="precio">Precio (MXN) <abbr title="obligatorio">*</abbr>
                        <input type="number" id="precio" name="precio" required min="0.01" step="0.01" value="${laptop.precio}">
                    </label>
                    <label for="stock">Existencias <abbr title="obligatorio">*</abbr>
                        <input type="number" id="stock" name="stock" required min="0" max="9999" value="${laptop.stock}">
                    </label>
                    <label for="fechaIngreso">Fecha de ingreso <abbr title="obligatorio">*</abbr>
                        <input type="date" id="fechaIngreso" name="fechaIngreso" required value="<fmt:formatDate value='${laptop.fechaIngreso}' pattern='yyyy-MM-dd'/>">
                    </label>
                    <fieldset class="opciones">
                        <legend>Condición <abbr title="obligatorio">*</abbr></legend>
                        <label><input type="radio" name="condicion" value="Nueva" required ${empty laptop.condicion or laptop.condicion eq 'Nueva' ? 'checked' : ''}> Nueva</label>
                        <label><input type="radio" name="condicion" value="Reacondicionada" ${laptop.condicion eq 'Reacondicionada' ? 'checked' : ''}> Reacondicionada</label>
                    </fieldset>
                    <fieldset class="opciones">
                        <legend>Opciones</legend>
                        <label><input type="checkbox" name="incluyeMochila" value="true" ${laptop.incluyeMochila ? 'checked' : ''}> Incluye mochila</label>
                        <label><input type="checkbox" name="disponible" value="true" ${empty laptop or laptop.disponible ? 'checked' : ''}> Disponible para venta</label>
                    </fieldset>
                    <label for="imagen" class="ancho-completo">Imagen del producto <c:if test="${empty laptop.id or laptop.id eq 0}"><abbr title="obligatorio">*</abbr></c:if>
                        <input type="file" id="imagen" name="imagen" accept="image/png, image/jpeg, image/webp" ${empty laptop.id or laptop.id eq 0 ? 'required' : ''}>
                        <small>Formatos PNG, JPG o WEBP (máx. 5 MB). Si editas y no eliges archivo se conserva la imagen actual.</small>
                    </label>
                    <label for="descripcion" class="ancho-completo">Descripción <abbr title="obligatorio">*</abbr>
                        <textarea id="descripcion" name="descripcion" rows="4" required maxlength="500"><c:out value="${laptop.descripcion}"/></textarea>
                    </label>
                    <p class="acciones ancho-completo">
                        <button type="submit" class="btn">Guardar laptop</button>
                        <a class="btn btn--secundario" href="${pageContext.request.contextPath}/admin/laptops">Cancelar</a>
                    </p>
                </fieldset>
            </form>
        </main>
        <%@include file="/WEB-INF/admin/fragments/footer.jspf"%>
    </body>
</html>
