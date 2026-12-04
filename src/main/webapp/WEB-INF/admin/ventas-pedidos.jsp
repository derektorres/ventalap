<%-- 
    Document   : ventas-pedidos
    Created on : 3 dic. 2026, 01:37:17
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
        <meta name="description" content="Seguimiento de pedidos y ventas">
        <meta name="robots" content="noindex, nofollow">
        <meta name="author" content="Equipo VentaLap">
        <title>VentaLap Admin | Pedidos y ventas</title>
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
            <h1>Pedidos y ventas</h1>
            <c:if test="${not empty mensajeExito}">
                <p class="aviso aviso--exito" role="status"><c:out value="${mensajeExito}"/></p>
            </c:if>
            <c:if test="${not empty mensajeError}">
                <p class="aviso aviso--error" role="alert"><c:out value="${mensajeError}"/></p>
            </c:if>

            <form method="get" action="${pageContext.request.contextPath}/admin/ventas-pedidos" class="formulario formulario--linea" role="search" aria-label="Filtrar pedidos">
                <label for="filtro-estado">Filtrar por estado
                    <select id="filtro-estado" name="estado">
                        <option value="">Todos (${totalPedidos})</option>
                        <c:forEach items="${['Pendiente', 'Pagado', 'Enviado', 'Entregado', 'Cancelado']}" var="est">
                            <option value="${est}" ${estadoFiltro eq est ? 'selected' : ''}>${est}</option>
                        </c:forEach>
                    </select>
                </label>
                <button type="submit" class="btn">Filtrar</button>
            </form>

            <section aria-labelledby="titulo-pedidos">
                <h2 id="titulo-pedidos">Pedidos</h2>
                <ul class="l-pedidos lista-limpia">
                    <c:forEach items="${pedidos}" var="p">
                        <li>
                            <article class="pedido">
                                <header>
                                    <h3>Pedido #${p.id}</h3>
                                    <span class="insignia"><c:out value="${p.estado}"/></span>
                                </header>
                                <dl>
                                    <dt>Cliente</dt>
                                    <dd>
                                        <c:choose>
                                            <c:when test="${not empty p.usuario}">
                                                <c:out value="${p.usuario.nombreCompleto}"/>
                                            </c:when>
                                            <c:otherwise>Cliente #${p.usuarioId}</c:otherwise>
                                        </c:choose>
                                    </dd>
                                    <dt>Fecha</dt>
                                    <dd><fmt:formatDate value="${p.fechaPedido}" pattern="dd/MM/yyyy HH:mm"/></dd>
                                    <dt>Envío a</dt>
                                    <dd><c:out value="${p.direccionEnvio}"/></dd>
                                </dl>
                                <c:if test="${not empty p.detalles}">
                                    <table class="tabla">
                                        <caption>Productos del pedido</caption>
                                        <thead>
                                            <tr>
                                                <th scope="col">Laptop</th>
                                                <th scope="col">Cant.</th>
                                                <th scope="col">Precio</th>
                                                <th scope="col">Subtotal</th>
                                            </tr>
                                        </thead>
                                        <tbody>
                                            <c:forEach items="${p.detalles}" var="d">
                                                <tr>
                                                    <th scope="row">#${d.laptopId}</th>
                                                    <td>${d.cantidad}</td>
                                                    <td><fmt:formatNumber value="${d.precioUnitario}" type="currency"/></td>
                                                    <td><fmt:formatNumber value="${d.subtotal}" type="currency"/></td>
                                                </tr>
                                            </c:forEach>
                                        </tbody>
                                    </table>
                                </c:if>
                                <p class="carrito__total"><span>Total</span> <span><fmt:formatNumber value="${p.total}" type="currency"/></span></p>
                                <form method="post" action="${pageContext.request.contextPath}/admin/ventas-pedidos" class="formulario--linea">
                                    <input type="hidden" name="accion" value="cambiarEstado">
                                    <input type="hidden" name="pedidoId" value="${p.id}">
                                    <label for="estado-${p.id}">Cambiar estado
                                        <select id="estado-${p.id}" name="estadoNuevo" required>
                                            <c:forEach items="${['Pendiente', 'Pagado', 'Enviado', 'Entregado', 'Cancelado']}" var="est">
                                                <option value="${est}" ${p.estado eq est ? 'selected' : ''}>${est}</option>
                                            </c:forEach>
                                        </select>
                                    </label>
                                    <button type="submit" class="btn btn--chico">Actualizar</button>
                                </form>
                            </article>
                        </li>
                    </c:forEach>
                </ul>
                <c:if test="${empty pedidos}">
                    <p class="aviso">Todavía no hay pedidos registrados con ese criterio.</p>
                </c:if>
            </section>

            <section aria-labelledby="titulo-ventas">
                <h2 id="titulo-ventas">Ventas (${totalVentas} &middot; Total: <fmt:formatNumber value="${totalIngresos}" type="currency"/>)</h2>
                <section class="tabla-scroll" tabindex="0" aria-label="Tabla de ventas">
                    <table class="tabla">
                        <caption>Ventas registradas</caption>
                        <thead>
                            <tr>
                                <th scope="col">Folio</th>
                                <th scope="col">Pedido</th>
                                <th scope="col">Fecha</th>
                                <th scope="col">Método de pago</th>
                                <th scope="col">Subtotal</th>
                                <th scope="col">IVA</th>
                                <th scope="col">Total</th>
                            </tr>
                        </thead>
                        <tbody>
                            <c:forEach items="${ventas}" var="v">
                                <tr>
                                    <th scope="row"><c:out value="${v.folio}"/></th>
                                    <td>#${v.pedidoId}</td>
                                    <td><fmt:formatDate value="${v.fechaVenta}" pattern="dd/MM/yyyy"/></td>
                                    <td><c:out value="${v.metodoPago}"/></td>
                                    <td><fmt:formatNumber value="${v.subtotal}" type="currency"/></td>
                                    <td><fmt:formatNumber value="${v.iva}" type="currency"/></td>
                                    <td><fmt:formatNumber value="${v.total}" type="currency"/></td>
                                </tr>
                            </c:forEach>
                            <c:if test="${empty ventas}">
                                <tr>
                                    <td colspan="7">Aún no hay ventas registradas.</td>
                                </tr>
                            </c:if>
                        </tbody>
                    </table>
                </section>
            </section>
        </main>
        <%@include file="/WEB-INF/admin/fragments/footer.jspf"%>
    </body>
</html>
