package com.campus.lostfound.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
public class SeoController {

    private final String configuredSiteUrl;

    public SeoController(@Value("${app.site-url:}") String configuredSiteUrl) {
        this.configuredSiteUrl = configuredSiteUrl == null ? "" : configuredSiteUrl.trim().replaceAll("/+$", "");
    }

    @GetMapping(value = "/robots.txt", produces = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<String> robotsTxt(HttpServletRequest request) {
        String baseUrl = resolveBaseUrl(request);
        String body = """
                User-agent: *
                Allow: /
                Disallow: /api/
                Disallow: /h2-console/

                Sitemap: %s/sitemap.xml
                """.formatted(baseUrl);
        return ResponseEntity.ok()
                .contentType(MediaType.TEXT_PLAIN)
                .body(body);
    }

    @GetMapping(value = "/sitemap.xml", produces = MediaType.APPLICATION_XML_VALUE)
    public ResponseEntity<String> sitemapXml(HttpServletRequest request) {
        String baseUrl = resolveBaseUrl(request);
        String body = """
                <?xml version="1.0" encoding="UTF-8"?>
                <urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">
                  <url>
                    <loc>%s/</loc>
                    <changefreq>daily</changefreq>
                    <priority>1.0</priority>
                  </url>
                </urlset>
                """.formatted(escapeXml(baseUrl));
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_XML)
                .body(body);
    }

    private String resolveBaseUrl(HttpServletRequest request) {
        if (!configuredSiteUrl.isEmpty()) {
            return configuredSiteUrl;
        }
        return ServletUriComponentsBuilder.fromContextPath(request).build().toUriString();
    }

    private String escapeXml(String value) {
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }
}
