/* 
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/JSP_Servlet/JavaScript.js to edit this template
 */


(function (global) {
    'use strict';

    const API = global.VentaLapAPI;
    if (!API) {
        console.error('VentaLapAPI no está disponible. Verifica que api.js se cargue antes que auth.js.');
        return;
    }

    // --- Helpers de sesion y roles ---

    function extraerSesion(respuesta) {
        const origen = (respuesta && respuesta.datos && typeof respuesta.datos === 'object')
            ? respuesta.datos
            : (respuesta || {});

        return {
            token: origen.token || respuesta?.token || null,
            usuario: origen.usuario || respuesta?.usuario || null
        };
    }

    function esAdministrador(usuario) {
        if (!usuario) return false;
        if (typeof usuario.rol === 'string') {
            return usuario.rol.toLowerCase().includes('admin');
        }
        if (usuario.rol && typeof usuario.rol.nombre === 'string') {
            return usuario.rol.nombre.toLowerCase().includes('admin');
        }
        return false;
    }

    function obtenerPrimerNombre(usuario) {
        if (!usuario) return 'Usuario';
        const nombre = (usuario.nombreCompleto || usuario.correo || 'Usuario').trim();
        return nombre.split(/\s+/)[0];
    }

    function mostrarMensaje(elemento, texto, tipo) {
        if (!elemento) return;
        elemento.textContent = texto || '';
        elemento.classList.remove('is-error', 'is-exito', 'is-cargando');
        if (tipo) {
            elemento.classList.add(tipo);
        }
    }

    function rutaSeguraRedireccion(fallback) {
        const params = new URLSearchParams(global.location.search);
        const next = params.get('redirect');
        if (next && next.startsWith('/') && !next.startsWith('//')) {
            return next;
        }
        return `${API.BASE_URL}${fallback}`;
    }

    // --- Barra de navegacion dinamica (header ul.menu) ---

    function actualizarNavegacion() {
        const menu = document.querySelector('header nav ul.menu');
        if (!menu) return;

        // Limpia elementos previos inyectados por auth.js si se re-ejecuta
        menu.querySelectorAll('[data-auth-item]').forEach((el) => el.remove());

        const linkLogin = menu.querySelector('a[href$="login.jsp"]');
        const linkRegistro = menu.querySelector('a[href$="registro.jsp"]');
        const liLogin = linkLogin ? linkLogin.closest('li') : null;
        const liRegistro = linkRegistro ? linkRegistro.closest('li') : null;

        if (!API.estaAutenticado()) {
            if (liLogin) liLogin.hidden = false;
            if (liRegistro) liRegistro.hidden = false;
            return;
        }

        const usuario = API.getUsuario();
        if (liLogin) liLogin.hidden = true;
        if (liRegistro) liRegistro.hidden = true;

        if (esAdministrador(usuario)) {
            const liAdmin = document.createElement('li');
            liAdmin.dataset.authItem = 'admin';
            const aAdmin = document.createElement('a');
            aAdmin.href = `${API.BASE_URL}/admin/laptops`;
            aAdmin.textContent = 'Administración';
            liAdmin.appendChild(aAdmin);
            menu.appendChild(liAdmin);
        }

        const liSaludo = document.createElement('li');
        liSaludo.dataset.authItem = 'usuario';
        const spanSaludo = document.createElement('span');
        spanSaludo.className = 'menu__usuario';
        spanSaludo.textContent = `Hola, ${obtenerPrimerNombre(usuario)}`;
        liSaludo.appendChild(spanSaludo);
        menu.appendChild(liSaludo);

        const liSalir = document.createElement('li');
        liSalir.dataset.authItem = 'logout';
        const btnSalir = document.createElement('button');
        btnSalir.type = 'button';
        btnSalir.id = 'btn-cerrar-sesion';
        btnSalir.className = 'btn btn--secundario btn--chico';
        btnSalir.textContent = 'Cerrar sesión';
        btnSalir.addEventListener('click', () => {
            API.cerrarSesion();
            global.dispatchEvent(new CustomEvent('ventalap:sesion-cambio', {
                detail: { autenticado: false, usuario: null }
            }));
            global.location.href = `${API.BASE_URL}/login.jsp?logout=1`;
        });
        liSalir.appendChild(btnSalir);
        menu.appendChild(liSalir);
    }

    // --- Formulario de Inicio de Sesion (login.jsp) ---

    function inicializarLogin() {
        const form = document.getElementById('form-login');
        if (!form) return;

        const inputCorreo = document.getElementById('login-correo');
        const inputPassword = document.getElementById('login-password');
        const mensajeEl = document.getElementById('login-mensaje');
        const btnEnviar = form.querySelector('button[type="submit"]');

        form.addEventListener('submit', async (event) => {
            event.preventDefault();

            const correo = inputCorreo ? inputCorreo.value.trim() : '';
            const password = inputPassword ? inputPassword.value : '';

            if (!correo) {
                mostrarMensaje(mensajeEl, 'Ingresa tu correo electrónico.', 'is-error');
                if (inputCorreo) inputCorreo.focus();
                return;
            }
            if (inputCorreo && inputCorreo.validity.typeMismatch) {
                mostrarMensaje(mensajeEl, 'Ingresa un correo electrónico válido.', 'is-error');
                inputCorreo.focus();
                return;
            }
            if (!password) {
                mostrarMensaje(mensajeEl, 'Ingresa tu contraseña.', 'is-error');
                if (inputPassword) inputPassword.focus();
                return;
            }

            if (btnEnviar) btnEnviar.disabled = true;
            mostrarMensaje(mensajeEl, 'Verificando credenciales…', 'is-cargando');

            try {
                const respuesta = await API.auth.login(correo, password);
                const { token, usuario } = extraerSesion(respuesta);

                if (!token || !usuario) {
                    throw new Error('El servidor no devolvió los datos de sesión esperados.');
                }

                API.guardarSesion(token, usuario);
                global.dispatchEvent(new CustomEvent('ventalap:sesion-cambio', {
                    detail: { autenticado: true, usuario }
                }));

                // Si es administrador, enviamos el formulario a /admin/login para abrir HttpSession
                if (esAdministrador(usuario) && form.getAttribute('action')) {
                    mostrarMensaje(mensajeEl, 'Accediendo al panel de administración…', 'is-exito');
                    HTMLFormElement.prototype.submit.call(form);
                    return;
                }

                mostrarMensaje(mensajeEl, 'Inicio de sesión exitoso. Redirigiendo…', 'is-exito');
                global.location.href = rutaSeguraRedireccion('/index.jsp');
            } catch (error) {
                mostrarMensaje(mensajeEl, error.message || 'Correo o contraseña incorrectos.', 'is-error');
                if (btnEnviar) btnEnviar.disabled = false;
            }
        });
    }

    // --- Formulario de Registro (registro.jsp) ---

    function inicializarRegistro() {
        const form = document.getElementById('form-registro');
        if (!form) return;

        const inputNombre = document.getElementById('reg-nombre');
        const inputCorreo = document.getElementById('reg-correo');
        const inputTelefono = document.getElementById('reg-telefono');
        const inputNacimiento = document.getElementById('reg-nacimiento');
        const inputPassword = document.getElementById('reg-password');
        const inputConfirmar = document.getElementById('reg-confirmar');
        const checkTerminos = form.querySelector('input[name="terminos"]');
        const mensajeEl = document.getElementById('registro-mensaje');
        const btnEnviar = form.querySelector('button[type="submit"]');

        const regexTelefono = /^[0-9]{10}$/;
        const regexPassword = /^(?=.*\d)(?=.*[A-Za-z]).{8,}$/;

        form.addEventListener('submit', async (event) => {
            event.preventDefault();

            const nombreCompleto = inputNombre ? inputNombre.value.trim() : '';
            const correo = inputCorreo ? inputCorreo.value.trim() : '';
            const telefono = inputTelefono ? inputTelefono.value.trim() : '';
            const fechaNacimiento = inputNacimiento ? inputNacimiento.value : '';
            const password = inputPassword ? inputPassword.value : '';
            const confirmar = inputConfirmar ? inputConfirmar.value : '';

            if (nombreCompleto.length < 3 || nombreCompleto.length > 100) {
                mostrarMensaje(mensajeEl, 'Tu nombre completo debe tener entre 3 y 100 caracteres.', 'is-error');
                if (inputNombre) inputNombre.focus();
                return;
            }
            if (!correo || (inputCorreo && inputCorreo.validity.typeMismatch)) {
                mostrarMensaje(mensajeEl, 'Ingresa un correo electrónico válido.', 'is-error');
                if (inputCorreo) inputCorreo.focus();
                return;
            }
            if (telefono && !regexTelefono.test(telefono)) {
                mostrarMensaje(mensajeEl, 'El teléfono debe contener exactamente 10 dígitos numéricos.', 'is-error');
                if (inputTelefono) inputTelefono.focus();
                return;
            }
            if (!fechaNacimiento || (inputNacimiento && !inputNacimiento.checkValidity())) {
                mostrarMensaje(mensajeEl, 'Ingresa una fecha de nacimiento válida (entre 1920 y 2008).', 'is-error');
                if (inputNacimiento) inputNacimiento.focus();
                return;
            }
            if (!regexPassword.test(password)) {
                mostrarMensaje(mensajeEl, 'La contraseña debe tener al menos 8 caracteres, con letras y números.', 'is-error');
                if (inputPassword) inputPassword.focus();
                return;
            }
            if (password !== confirmar) {
                mostrarMensaje(mensajeEl, 'Las contraseñas no coinciden.', 'is-error');
                if (inputConfirmar) inputConfirmar.focus();
                return;
            }
            if (checkTerminos && !checkTerminos.checked) {
                mostrarMensaje(mensajeEl, 'Debes aceptar los términos y el aviso de privacidad.', 'is-error');
                checkTerminos.focus();
                return;
            }

            if (btnEnviar) btnEnviar.disabled = true;
            mostrarMensaje(mensajeEl, 'Creando tu cuenta…', 'is-cargando');

            try {
                const respuesta = await API.auth.register(nombreCompleto, correo, password);
                const { token, usuario } = extraerSesion(respuesta);

                if (token && usuario) {
                    API.guardarSesion(token, usuario);
                    global.dispatchEvent(new CustomEvent('ventalap:sesion-cambio', {
                        detail: { autenticado: true, usuario }
                    }));
                    mostrarMensaje(mensajeEl, 'Cuenta creada correctamente. Redirigiendo…', 'is-exito');
                    global.location.href = `${API.BASE_URL}/index.jsp`;
                    return;
                }

                mostrarMensaje(mensajeEl, 'Cuenta creada correctamente. Ahora puedes iniciar sesión.', 'is-exito');
                global.setTimeout(() => {
                    global.location.href = `${API.BASE_URL}/login.jsp`;
                }, 1200);
            } catch (error) {
                mostrarMensaje(mensajeEl, error.message || 'No se pudo completar el registro.', 'is-error');
                if (btnEnviar) btnEnviar.disabled = false;
            }
        });
    }

    // --- Inicializacion ---

    document.addEventListener('DOMContentLoaded', () => {
        actualizarNavegacion();
        inicializarLogin();
        inicializarRegistro();
    });

    global.VentaLapAuth = {
        actualizarNavegacion,
        esAdministrador
    };
})(window);