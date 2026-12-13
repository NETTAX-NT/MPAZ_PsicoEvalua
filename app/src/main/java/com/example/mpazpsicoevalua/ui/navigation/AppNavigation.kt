package com.example.mpazpsicoevalua.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.mpazpsicoevalua.ui.MainViewModel
import com.example.mpazpsicoevalua.ui.Sesion
import com.example.mpazpsicoevalua.ui.screens.auth.CodigoEstudianteScreen
import com.example.mpazpsicoevalua.ui.screens.auth.InicioScreen
import com.example.mpazpsicoevalua.ui.screens.auth.LoginPsicologoScreen
import com.example.mpazpsicoevalua.ui.screens.estudiante.FinScreen
import com.example.mpazpsicoevalua.ui.screens.estudiante.PerfilAlumnoScreen
import com.example.mpazpsicoevalua.ui.screens.estudiante.PruebaScreen
import com.example.mpazpsicoevalua.ui.screens.psicologo.AlumnosScreen
import com.example.mpazpsicoevalua.ui.screens.psicologo.CatalogoScreen
import com.example.mpazpsicoevalua.ui.screens.psicologo.DetalleAplicacionScreen
import com.example.mpazpsicoevalua.ui.screens.psicologo.HistorialScreen
import com.example.mpazpsicoevalua.ui.screens.psicologo.MaterialEditorScreen
import com.example.mpazpsicoevalua.ui.screens.psicologo.MaterialesScreen
import com.example.mpazpsicoevalua.ui.screens.psicologo.NuevaAplicacionScreen
import com.example.mpazpsicoevalua.ui.screens.psicologo.PerfilPsicologoScreen
import com.example.mpazpsicoevalua.ui.screens.psicologo.PsicologoHomeScreen
import com.example.mpazpsicoevalua.ui.screens.psicologo.ResultadosScreen

object Rutas {
    const val INICIO = "inicio"
    const val LOGIN = "login_psicologo"
    const val CODIGO = "codigo_estudiante"

    // Todo lo que empieza con "psicologo/" exige sesión de psicólogo
    const val HOME = "psicologo/home"
    const val PERFIL_PSI = "psicologo/perfil"
    const val CATALOGO = "psicologo/catalogo"
    const val NUEVA = "psicologo/nueva/{instrumentoId}"
    const val DETALLE = "psicologo/detalle/{aplicacionId}"
    const val HISTORIAL = "psicologo/historial"
    const val MATERIALES = "psicologo/materiales"
    const val MATERIAL = "psicologo/material/{instrumentoId}"   // 0 = material nuevo
    const val ALUMNOS = "psicologo/alumnos"
    const val RESULTADOS = "psicologo/resultados"

    // Todo lo que empieza con "alumno/" exige sesión de alumno
    const val ALUMNO_HOME = "alumno/home"
    const val PRUEBA = "alumno/prueba"
    const val FIN = "alumno/fin"

    fun nueva(instrumentoId: Int) = "psicologo/nueva/$instrumentoId"
    fun detalle(aplicacionId: Int) = "psicologo/detalle/$aplicacionId"
    fun material(instrumentoId: Int) = "psicologo/material/$instrumentoId"
}

private enum class Rol { PSICOLOGO, ALUMNO }

private fun rolRequerido(ruta: String?): Rol? = when {
    ruta == null -> null
    ruta.startsWith("psicologo/") -> Rol.PSICOLOGO
    ruta.startsWith("alumno/") -> Rol.ALUMNO
    else -> null
}

private fun tieneAcceso(rol: Rol?, sesion: Sesion): Boolean = when (rol) {
    null -> true
    Rol.PSICOLOGO -> sesion is Sesion.Psicologo
    Rol.ALUMNO -> sesion is Sesion.Alumno
}

private fun irAInicio(nav: NavHostController) {
    nav.navigate(Rutas.INICIO) {
        popUpTo(nav.graph.id) { inclusive = true }
        launchSingleTop = true
    }
}

/** Muestra el contenido solo si la sesión tiene el rol que la pantalla exige. */
@Composable
private fun Protegido(rol: Rol, vm: MainViewModel, contenido: @Composable () -> Unit) {
    val sesion by vm.sesion.collectAsState()
    if (tieneAcceso(rol, sesion)) contenido()
}

@Composable
fun AppNavigation(vm: MainViewModel) {
    val nav = rememberNavController()
    val sesion by vm.sesion.collectAsState()
    val rutaActual = nav.currentBackStackEntryAsState().value?.destination?.route

    // Guardia global: si la sesión se cierra o no corresponde al rol de la pantalla, vuelve al inicio.
    // Cubre sesión vencida, usuario desactivado y cualquier intento de llegar a una ruta ajena.
    LaunchedEffect(sesion, rutaActual) {
        if (!tieneAcceso(rolRequerido(rutaActual), sesion)) irAInicio(nav)
    }

    NavHost(navController = nav, startDestination = Rutas.INICIO) {

        composable(Rutas.INICIO) {
            // Volver al inicio siempre cierra la sesión
            LaunchedEffect(Unit) { vm.cerrarSesion() }
            InicioScreen(
                vm = vm,
                onPsicologo = { nav.navigate(Rutas.LOGIN) },
                onEstudiante = { nav.navigate(Rutas.CODIGO) }
            )
        }

        composable(Rutas.LOGIN) {
            LoginPsicologoScreen(
                vm = vm,
                onExito = { nav.navigate(Rutas.HOME) { popUpTo(Rutas.INICIO) } },
                onVolver = { nav.popBackStack() }
            )
        }

        composable(Rutas.CODIGO) {
            CodigoEstudianteScreen(
                vm = vm,
                onIngreso = { nav.navigate(Rutas.ALUMNO_HOME) { popUpTo(Rutas.INICIO) } },
                onVolver = { nav.popBackStack() }
            )
        }

        // ---------- Perfil psicólogo (protegido) ----------

        composable(Rutas.HOME) {
            Protegido(Rol.PSICOLOGO, vm) {
                PsicologoHomeScreen(
                    vm = vm,
                    onCatalogo = { nav.navigate(Rutas.CATALOGO) },
                    onMateriales = { nav.navigate(Rutas.MATERIALES) },
                    onAlumnos = { nav.navigate(Rutas.ALUMNOS) },
                    onResultados = { nav.navigate(Rutas.RESULTADOS) },
                    onPerfil = { nav.navigate(Rutas.PERFIL_PSI) },
                    onHistorial = { nav.navigate(Rutas.HISTORIAL) },
                    onDetalle = { id -> nav.navigate(Rutas.detalle(id)) },
                    onSalir = { irAInicio(nav) }
                )
            }
        }

        composable(Rutas.PERFIL_PSI) {
            Protegido(Rol.PSICOLOGO, vm) { PerfilPsicologoScreen(vm, onVolver = { nav.popBackStack() }) }
        }

        composable(Rutas.CATALOGO) {
            Protegido(Rol.PSICOLOGO, vm) {
                CatalogoScreen(
                    vm = vm,
                    onElegir = { id -> nav.navigate(Rutas.nueva(id)) },
                    onVolver = { nav.popBackStack() }
                )
            }
        }

        composable(
            Rutas.NUEVA,
            arguments = listOf(navArgument("instrumentoId") { type = NavType.IntType })
        ) { entry ->
            val instrumentoId = entry.arguments?.getInt("instrumentoId") ?: 0
            Protegido(Rol.PSICOLOGO, vm) {
                NuevaAplicacionScreen(
                    vm = vm,
                    instrumentoId = instrumentoId,
                    onListo = { nav.popBackStack(Rutas.HOME, inclusive = false) },
                    onVolver = { nav.popBackStack() }
                )
            }
        }

        composable(
            Rutas.DETALLE,
            arguments = listOf(navArgument("aplicacionId") { type = NavType.IntType })
        ) { entry ->
            val aplicacionId = entry.arguments?.getInt("aplicacionId") ?: 0
            Protegido(Rol.PSICOLOGO, vm) {
                DetalleAplicacionScreen(vm = vm, aplicacionId = aplicacionId, onVolver = { nav.popBackStack() })
            }
        }

        composable(Rutas.HISTORIAL) {
            Protegido(Rol.PSICOLOGO, vm) { HistorialScreen(vm = vm, onVolver = { nav.popBackStack() }) }
        }

        composable(Rutas.MATERIALES) {
            Protegido(Rol.PSICOLOGO, vm) {
                MaterialesScreen(
                    vm = vm,
                    onAbrir = { id -> nav.navigate(Rutas.material(id)) },
                    onVolver = { nav.popBackStack() }
                )
            }
        }

        composable(
            Rutas.MATERIAL,
            arguments = listOf(navArgument("instrumentoId") { type = NavType.IntType })
        ) { entry ->
            val instrumentoId = entry.arguments?.getInt("instrumentoId") ?: 0
            Protegido(Rol.PSICOLOGO, vm) {
                MaterialEditorScreen(vm = vm, instrumentoId = instrumentoId, onVolver = { nav.popBackStack() })
            }
        }

        composable(Rutas.ALUMNOS) {
            Protegido(Rol.PSICOLOGO, vm) { AlumnosScreen(vm = vm, onVolver = { nav.popBackStack() }) }
        }

        composable(Rutas.RESULTADOS) {
            Protegido(Rol.PSICOLOGO, vm) {
                ResultadosScreen(
                    vm = vm,
                    onDetalle = { id -> nav.navigate(Rutas.detalle(id)) },
                    onVolver = { nav.popBackStack() }
                )
            }
        }

        // ---------- Perfil alumno (protegido) ----------

        composable(Rutas.ALUMNO_HOME) {
            Protegido(Rol.ALUMNO, vm) {
                PerfilAlumnoScreen(
                    vm = vm,
                    onComenzar = { nav.navigate(Rutas.PRUEBA) { popUpTo(Rutas.INICIO) } },
                    onSalir = { irAInicio(nav) }
                )
            }
        }

        composable(Rutas.PRUEBA) {
            Protegido(Rol.ALUMNO, vm) {
                PruebaScreen(vm = vm, onTerminar = { nav.navigate(Rutas.FIN) { popUpTo(Rutas.INICIO) } })
            }
        }

        composable(Rutas.FIN) {
            Protegido(Rol.ALUMNO, vm) { FinScreen(onSalir = { irAInicio(nav) }) }
        }
    }
}
