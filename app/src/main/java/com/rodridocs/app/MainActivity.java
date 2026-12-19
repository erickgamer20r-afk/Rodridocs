package com.rodridocs.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

public class MainActivity extends Activity {
    private LinearLayout root;
    private LinearLayout messages;
    private EditText composer;
    private TextView modelStatus;
    private static final int PICK_MODEL = 41;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        showChat();
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }

    private TextView text(String value, int size) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(0xFFEAF0FF);
        return t;
    }

    private Button button(String value) {
        Button b = new Button(this);
        b.setText(value);
        return b;
    }

    private void base(String heading, String subtitle) {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(18), dp(18), dp(12));
        root.setBackgroundColor(0xFF101522);
        setContentView(root);

        TextView title = text(heading, 26);
        title.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(title);

        TextView sub = text(subtitle, 13);
        sub.setTextColor(0xFF9EABC4);
        root.addView(sub);

        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        Button chat = button("Chat");
        chat.setOnClickListener(v -> showChat());
        nav.addView(chat);
        Button memory = button("Memoria");
        memory.setOnClickListener(v -> showMemory());
        nav.addView(memory);
        Button settings = button("Ajustes");
        settings.setOnClickListener(v -> showSettings());
        nav.addView(settings);
        root.addView(nav);
    }

    private void showChat() {
        base("Rodri Docs", "Asistente independiente · modo local");
        modelStatus = text("Modelo: " + getPreferences(0).getString("model_name", "no importado"), 12);
        modelStatus.setTextColor(0xFF9EABC4);
        root.addView(modelStatus);

        ScrollView scroll = new ScrollView(this);
        messages = new LinearLayout(this);
        messages.setOrientation(LinearLayout.VERTICAL);
        messages.setPadding(0, dp(12), 0, dp(12));
        scroll.addView(messages);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        addMessage("Rodri Docs", "¡Hola! Soy Rodri Docs. La interfaz ya está preparada. Importa un modelo GGUF desde Ajustes cuando quieras.");
        composer = new EditText(this);
        composer.setSingleLine(false);
        composer.setMinLines(1);
        composer.setHint("Escribe un mensaje...");
        composer.setTextColor(0xFFFFFFFF);
        composer.setHintTextColor(0xFF8995AA);
        root.addView(composer);

        Button send = button("Enviar");
        send.setOnClickListener(v -> {
            String value = composer.getText().toString().trim();
            if (!value.isEmpty()) {
                addMessage("Tú", value);
                composer.setText("");
                addMessage("Rodri Docs", "He guardado tu mensaje en esta sesión. El motor de inferencia GGUF todavía está pendiente de integrar en la APK.");
            }
        });
        root.addView(send);
    }

    private void addMessage(String who, String body) {
        TextView item = text(who + "\n" + body, 15);
        item.setPadding(dp(12), dp(10), dp(12), dp(10));
        item.setBackgroundColor(0xFF1C2638);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, dp(5), 0, dp(5));
        messages.addView(item, lp);
    }

    private void showMemory() {
        base("Memoria local", "Notas guardadas en este dispositivo");
        EditText note = new EditText(this);
        note.setHint("Escribe una nota para la memoria...");
        note.setTextColor(0xFFFFFFFF);
        note.setHintTextColor(0xFF8995AA);
        root.addView(note);
        Button save = button("Guardar nota");
        save.setOnClickListener(v -> {
            String old = getPreferences(0).getString("memory", "");
            String value = note.getText().toString().trim();
            if (!value.isEmpty()) {
                getPreferences(0).edit().putString("memory", old + (old.isEmpty() ? "" : "\n") + value).apply();
                Toast.makeText(this, "Nota guardada", Toast.LENGTH_SHORT).show();
                note.setText("");
            }
        });
        root.addView(save);
        TextView saved = text(getPreferences(0).getString("memory", "Todavía no hay notas."), 14);
        root.addView(saved);
    }

    private void showSettings() {
        base("Ajustes", "Configuración del asistente");
        TextView status = text("Modelo GGUF: " + getPreferences(0).getString("model_name", "No importado"), 15);
        root.addView(status);
        Button importButton = button("Importar modelo GGUF");
        importButton.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.setType("*/*");
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(intent, PICK_MODEL);
        });
        root.addView(importButton);
        TextView info = text("Rodri Docs está diseñado para funcionar sin conexión. La importación guarda el archivo en el almacenamiento privado de la app. El motor llama.cpp para Android se integrará en la siguiente etapa.", 14);
        info.setPadding(0, dp(12), 0, 0);
        root.addView(info);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_MODEL && resultCode == RESULT_OK && data != null) {
            Uri uri = data.getData();
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                File target = new File(getFilesDir(), "modelo.gguf");
                try (FileOutputStream out = new FileOutputStream(target)) {
                    byte[] buffer = new byte[1024 * 1024];
                    int count;
                    while ((count = in.read(buffer)) != -1) out.write(buffer, 0, count);
                }
                getPreferences(0).edit().putString("model_name", target.getName() + " (" + target.length() / (1024 * 1024) + " MB)").apply();
                Toast.makeText(this, "Modelo importado. Falta conectar el motor de IA.", Toast.LENGTH_LONG).show();
            } catch (Exception e) {
                new AlertDialog.Builder(this).setMessage("No se pudo importar el archivo: " + e.getMessage()).setPositiveButton("OK", null).show();
            }
        }
    }
}
