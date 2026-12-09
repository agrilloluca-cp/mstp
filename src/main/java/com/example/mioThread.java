package com.example;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

public class mioThread extends Thread {

    private Socket s;
    private static final String[][] TIPI = {
            { "txt", "text/plain; charset=utf-8" },
            { "md", "text/markdown; charset=utf-8" },
            { "csv", "text/csv; charset=utf-8" }
    };

    public mioThread(Socket s) {
        this.s = s;
    }

    @Override
    public void run() {
        try (Socket socket = this.s;
                BufferedReader in = new BufferedReader(
                        new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                PrintWriter out = new PrintWriter(
                        new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true)) {

            String richiesta = in.readLine();
            if (richiesta == null) {
                return;
            }

            System.out.println("Ricevuto: " + richiesta);

            String richiestaPulita = richiesta.trim();
            if (richiestaPulita.isEmpty()) {
                inviaErrore(out, "400 Bad Request");
                return;
            }

            String[] parti = richiestaPulita.split("\\s+");

            if (!parti[0].equals("LEGGI")) {
                inviaErrore(out, "501 Not Implemented");
                return;
            }

            if (parti.length != 2 || !isNomeValido(parti[1])) {
                inviaErrore(out, "400 Bad Request");
                return;
            }

            String nomeBase = parti[1];
            File cartella = new File("documenti");
            File fileTrovato = null;
            String contentTypeTrovato = null;

            for (String[] rigaTipo : TIPI) {
                String ext = rigaTipo[0];
                String mime = rigaTipo[1];

                File candidato = new File(cartella, nomeBase + "." + ext);
                System.out.println("Cerco in: " + candidato.getAbsolutePath());
                if (candidato.isFile()) {
                    fileTrovato = candidato;
                    contentTypeTrovato = mime;
                    break;
                }
            }

            if (fileTrovato == null) {
                inviaErrore(out, "404 Not Found");
                return;
            }

            boolean statoInviato = false;
            try {
                byte[] dati = Files.readAllBytes(fileTrovato.toPath());
                String contenuto = new String(dati, StandardCharsets.UTF_8);

                out.println("OK FILE");
                out.println("Content-Type: " + contentTypeTrovato);
                out.println("Content-Length: " + dati.length);
                out.println();
                out.print(contenuto);
                out.flush();
            } catch (IOException e) {
                if (!statoInviato) {
                    inviaErrore(out, "500 Internal Server Error");
                } else {
                    System.err.println("Errore durante l'invio del file: " + e.getMessage());
                }
            }

        } catch (IOException e) {
            System.err.println("Errore di comunicazione con il client: " + e.getMessage());
        }
    }

    private boolean isNomeValido(String nome) {
        if (nome.contains(".") || nome.contains("/") || nome.contains("\\")) {
            return false;
        }
        return true;
    }

    private void inviaErrore(PrintWriter out, String errore) {
        out.println(errore);
        out.println();
    }
}
