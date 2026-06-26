package com.kant.streaming;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import com.sun.net.httpserver.HttpServer;

/**
 * Streams songs and videos from folders.
 */
public class HLSLikeStreamer {
	private static final String ROOT_DIR = "/Users/shashikant/Documents/projects/pocs/videoStreaming/songs";
	private static final int PORT = 8080;

	public static void main(String[] args) throws IOException {
		// System.out.println("Current working directory: " + currentPath);
		// System.out.println(Files.exists(currentPath));

		HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);

		server.createContext("/", exchange -> {
			// Enable CORS for the player
			exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
			exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "video-stream-type, Content-Type");

			if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
				exchange.sendResponseHeaders(204, -1);
				return;
			}
			String requestPath = exchange.getRequestURI().getPath();

			// Serve the index.html if root is requested
			if (requestPath.equals("/") || requestPath.equals("/index.html")) {
				sendHtml(exchange);
				return;
			}

			// Map URL path to file system path
			Path file = Paths.get(ROOT_DIR, requestPath.substring(1));
			System.out.println(file);

			if (Files.exists(file) && !Files.isDirectory(file)) {
				// Set correct Content-Type
				if (file.endsWith(".m3u8")) {
					exchange.getResponseHeaders().set("Content-Type", "application/x-mpegURL");

				} else if (requestPath.endsWith(".ts")) {
					exchange.getResponseHeaders().set("Content-Type", "video/MP2T");
				}

				byte[] response = Files.readAllBytes(file);
				exchange.sendResponseHeaders(200, response.length);
				try (OutputStream os = exchange.getResponseBody()) {
					os.write(response);
				}
			} else {
				exchange.sendResponseHeaders(404, -1);
			}
		});

		server.start();
		System.out.println("Server started on http://localhost:" + PORT);
	}

	private static void sendHtml(com.sun.net.httpserver.HttpExchange exchange) throws IOException {
		String response = getHtmlContent();
		exchange.getResponseHeaders().set("Content-Type", "text/html");
		exchange.sendResponseHeaders(200, response.length());
		try (OutputStream os = exchange.getResponseBody()) {
			os.write(response.getBytes());
		}
	}

	private static String getHtmlContent() throws IOException {
		String htmlContent = Files.readString(Path.of("resources/index.html").toAbsolutePath());
		return htmlContent;
	}
}
