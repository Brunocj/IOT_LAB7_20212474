package com.example.lab6;

import android.content.Context;
import android.text.TextUtils;
import android.util.Log;

import androidx.annotation.NonNull;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import org.json.JSONException;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class AuthService {

    // 🔁 Ahora queremos usar el microservicio
    private static final boolean USE_LOCAL_VALIDATION = false;

    // 👉 CAMBIA ESTA URL SEGÚN DÓNDE PRUEBES:
    // Emulador: 10.0.2.2 apunta al localhost de tu PC
    private static final String REGISTRO_BASE_URL = "http://10.0.2.2:8020";
    // Celular físico: usa la IP local de tu PC, por ejemplo:
    // private static final String REGISTRO_BASE_URL = "http://192.168.1.34:8020";

    private final FirebaseAuth auth;
    private final FirebaseFirestore db;
    private final Context appContext;
    private final RequestQueue requestQueue;

    // Callback genérico para operaciones de auth
    public interface AuthCallback {
        void onSuccess();
        void onError(String errorMessage);
    }

    public AuthService(Context context) {
        this.appContext = context.getApplicationContext();
        this.auth = FirebaseAuth.getInstance();
        this.db = FirebaseFirestore.getInstance();
        this.requestQueue = Volley.newRequestQueue(appContext);
    }

    // 1) CONEXIÓN / INICIALIZACIÓN
    public FirebaseAuth getAuth() {
        return auth;
    }

    // 2) INICIO DE SESIÓN
    public void login(String email, String password, final AuthCallback callback) {
        if (TextUtils.isEmpty(email)) {
            callback.onError("Ingrese su correo.");
            return;
        }
        if (TextUtils.isEmpty(password)) {
            callback.onError("Ingrese su contraseña.");
            return;
        }

        auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(new OnCompleteListener<AuthResult>() {
                    @Override
                    public void onComplete(@NonNull Task<AuthResult> task) {
                        if (task.isSuccessful()) {
                            callback.onSuccess();
                        } else {
                            String msg = (task.getException() != null)
                                    ? task.getException().getMessage()
                                    : "Error al iniciar sesión.";
                            callback.onError(msg);
                        }
                    }
                });
    }

    // 3) RECUPERACIÓN DE CONTRASEÑA
    public void enviarCorreoRecuperacion(String email, final AuthCallback callback) {
        if (TextUtils.isEmpty(email)) {
            callback.onError("Ingrese su correo para restablecer la contraseña.");
            return;
        }

        auth.sendPasswordResetEmail(email)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        callback.onSuccess();
                    } else {
                        String msg = (task.getException() != null)
                                ? task.getException().getMessage()
                                : "No se pudo enviar el correo de restablecimiento.";
                        callback.onError(msg);
                    }
                });
    }

    // 4) CIERRE DE SESIÓN
    public void logout() {
        auth.signOut();
    }

    // 5) REGISTRO DE NUEVOS USUARIOS
    public void registrarUsuario(
            String nombre,
            String dni,
            String correo,
            String password,
            final AuthCallback callback
    ) {
        // Validaciones mínimas en la app
        if (TextUtils.isEmpty(nombre)) {
            callback.onError("Ingrese su nombre.");
            return;
        }
        if (TextUtils.isEmpty(dni)) {
            callback.onError("Ingrese su DNI.");
            return;
        }
        if (TextUtils.isEmpty(correo)) {
            callback.onError("Ingrese su correo.");
            return;
        }
        if (TextUtils.isEmpty(password)) {
            callback.onError("Ingrese una contraseña.");
            return;
        }

        // Paso 1: VALIDAR DNI + CORREO (ahora mediante microservicio)
        validarDniYCorreo(nombre, dni, correo, new AuthCallback() {
            @Override
            public void onSuccess() {
                // Paso 2: Si la validación fue OK → crear usuario en FirebaseAuth
                crearUsuarioFirebase(nombre, dni, correo, password, callback);
            }

            @Override
            public void onError(String errorMessage) {
                // Si la validación falla → NO crear usuario
                callback.onError(errorMessage);
            }
        });
    }

    // ====== VALIDACIÓN DNI + CORREO ======
    private void validarDniYCorreo(String nombre, String dni, String correo, final AuthCallback callback) {

        if (USE_LOCAL_VALIDATION) {
            // 🔹 MODO LOCAL (por si quieres probar sin backend)
            if (dni.length() != 8 || !dni.matches("\\d{8}")) {
                callback.onError("El DNI no tiene un formato válido (debe tener 8 dígitos).");
                return;
            }
            if (!correo.endsWith("@pucp.edu.pe")) {
                callback.onError("El correo debe pertenecer al dominio @pucp.edu.pe.");
                return;
            }
            callback.onSuccess();
            return;
        }

        // 🔹 MODO REMOTO: llamamos al microservicio registro-service
        String url = REGISTRO_BASE_URL + "/registro";
        Log.d("AuthService", "Llamando a URL: " + url);

        try {
            JSONObject json = new JSONObject();
            json.put("dni", dni);
            json.put("correo", correo);
            final String requestBody = json.toString();

            StringRequest request = new StringRequest(
                    Request.Method.POST,
                    url,
                    response -> {
                        // 200 OK → validación exitosa
                        callback.onSuccess();
                    },
                    error -> {
                        String msg;

                        if (error.networkResponse != null) {
                            int statusCode = error.networkResponse.statusCode;
                            String body = new String(error.networkResponse.data, StandardCharsets.UTF_8);
                            Log.e("AuthService", "Error Volley status=" + statusCode + " body=" + body);

                            if (statusCode == 400 && body != null && !body.isEmpty()) {
                                // El backend envía el mensaje de error en el body (texto plano)
                                msg = body;
                            } else if (statusCode == 503) {
                                msg = "El servicio de validación no está disponible. Intente nuevamente más tarde.";
                            } else {
                                msg = "Error al validar con el servidor (" + statusCode + ").";
                            }
                        } else {
                            Log.e("AuthService", "Volley error sin networkResponse", error);
                            msg = "No se pudo conectar con el servidor de validación.";
                        }

                        callback.onError(msg);
                    }
            ) {
                @Override
                public byte[] getBody() {
                    return requestBody.getBytes(StandardCharsets.UTF_8);
                }

                @Override
                public String getBodyContentType() {
                    return "application/json; charset=utf-8";
                }
            };

            requestQueue.add(request);

        } catch (JSONException e) {
            callback.onError("Error al preparar la solicitud de validación.");
        }
    }

    // ====== CREAR USUARIO EN FIREBASE + GUARDAR EN DB ======

    private void crearUsuarioFirebase(
            String nombre,
            String dni,
            String correo,
            String password,
            final AuthCallback callback
    ) {
        auth.createUserWithEmailAndPassword(correo, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        String uid = auth.getCurrentUser().getUid();

                        Map<String, Object> usuarioMap = new HashMap<>();
                        usuarioMap.put("uid", uid);
                        usuarioMap.put("nombre", nombre);
                        usuarioMap.put("dni", dni);
                        usuarioMap.put("correo", correo);

                        db.collection("usuarios")
                                .document(uid)
                                .set(usuarioMap)
                                .addOnCompleteListener(taskDb -> {
                                    if (taskDb.isSuccessful()) {
                                        callback.onSuccess();
                                    } else {
                                        String msg = (taskDb.getException() != null)
                                                ? taskDb.getException().getMessage()
                                                : "Error al guardar datos del usuario.";
                                        callback.onError(msg);
                                    }
                                });

                    } else {
                        String msg = (task.getException() != null)
                                ? task.getException().getMessage()
                                : "No se pudo crear el usuario en Firebase.";
                        callback.onError(msg);
                    }
                });
    }
}
