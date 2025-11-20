package com.example.lab6;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class RegistroActivity extends AppCompatActivity {

    private EditText etNombre, etDni, etCorreo, etContrasena;
    private Button btnRegistrar;
    private ProgressBar progressBar;

    private AuthService authService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registro);

        authService = new AuthService(this);

        etNombre = findViewById(R.id.etNombreRegistro);
        etDni = findViewById(R.id.etDniRegistro);
        etCorreo = findViewById(R.id.etCorreoRegistro);
        etContrasena = findViewById(R.id.etContrasenaRegistro);
        btnRegistrar = findViewById(R.id.btnRegistrar);

        // Si quieres, añade un ProgressBar en el layout:
        // <ProgressBar android:id="@+id/progressBarRegistro" ... >
        //progressBar = findViewById(R.id.progressBarRegistro); // si no tienes, comenta esta línea

        if (progressBar != null) {
            progressBar.setVisibility(View.GONE);
        }

        btnRegistrar.setOnClickListener(v -> registrar());
    }

    private void registrar() {
        String nombre = etNombre.getText().toString().trim();
        String dni = etDni.getText().toString().trim();
        String correo = etCorreo.getText().toString().trim();
        String password = etContrasena.getText().toString().trim();

        if (progressBar != null) {
            progressBar.setVisibility(View.VISIBLE);
        }
        btnRegistrar.setEnabled(false);

        authService.registrarUsuario(nombre, dni, correo, password, new AuthService.AuthCallback() {
            @Override
            public void onSuccess() {
                if (progressBar != null) {
                    progressBar.setVisibility(View.GONE);
                }
                btnRegistrar.setEnabled(true);
                Toast.makeText(RegistroActivity.this, "Registro exitoso.", Toast.LENGTH_SHORT).show();
                finish(); // Vuelve al Login
            }

            @Override
            public void onError(String errorMessage) {
                if (progressBar != null) {
                    progressBar.setVisibility(View.GONE);
                }
                btnRegistrar.setEnabled(true);
                Toast.makeText(RegistroActivity.this, errorMessage, Toast.LENGTH_LONG).show();
            }
        });
    }
}