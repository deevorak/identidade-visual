package br.com.identidadevisual.pdf;

import br.com.identidadevisual.pdf.PdfManualGenerator.ManualPdfInput;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class PdfManualGeneratorTest {

    private final PdfManualGenerator generator = new PdfManualGenerator();

    @Test
    void shouldGenerateValidPdfWithCoverSectionsSwatchesAndInlineSvg() {
        String htmlSections = """
                <section>
                    <h2>2. Introducao &amp; Governanca</h2>
                    <p>Guia oficial da marca Cafe &amp; Arte.<br>Aprovado para uso digital e impresso.</p>
                    <div class="callout">
                        <strong>Big Idea:</strong> Artesania urbana com precisao editorial.
                    </div>
                </section>
                <section class="section-break">
                    <h2>4. Logotipo e Malha Construtiva</h2>
                    <div class="svg-container">
                        <svg width="220" height="90" viewBox="0 0 220 90" xmlns="http://www.w3.org/2000/svg">
                            <rect x="5" y="5" width="210" height="80" fill="#F8FAFC" stroke="#1B2A4A" stroke-width="2"/>
                            <circle cx="45" cy="45" r="22" fill="#D97706"/>
                            <text x="82" y="51" font-family="Helvetica" font-size="18" font-weight="bold" fill="#1B2A4A">CAFE ARTE</text>
                        </svg>
                    </div>
                </section>
                <section class="section-break">
                    <h2>5. Sistema Cromatico</h2>
                    <div class="swatch-row">
                        <div class="swatch-card">
                            <div class="swatch-box" style="background-color: #1B2A4A;"></div>
                            <div class="swatch-info"><strong>Azul Naval</strong><br/>HEX #1B2A4A<br/><span class="badge-pass">AA 12.6:1</span></div>
                        </div>
                        <div class="swatch-card">
                            <div class="swatch-box" style="background-color: #D97706;"></div>
                            <div class="swatch-info"><strong>Ambar Torrado</strong><br/>HEX #D97706<br/><span class="badge-fail">Texto pequeno: evitar</span></div>
                        </div>
                    </div>
                    <div class="token-block">:root {
                  --color-primary: #1B2A4A;
                  --color-accent: #D97706;
                }</div>
                </section>
                """;

        byte[] pdf = generator.generateManualPdf(new ManualPdfInput(
                "Cafe & Arte",
                "Manual de Identidade Visual e Diretrizes Web",
                "1.0",
                "#1B2A4A",
                "#334E68",
                "#D97706",
                "#F8FAFC",
                "#0F172A",
                htmlSections
        ));

        assertThat(pdf).isNotEmpty();
        String header = new String(pdf, 0, 5, StandardCharsets.US_ASCII);
        assertThat(header).isEqualTo("%PDF-");
        assertThat(pdf.length).isGreaterThan(3000);
    }

    @Test
    void shouldSanitizeDangerousSvgAndHtmlPayloadsAndGenerateValidPdf() {
        String maliciousHtml = """
                <section onclick="alert(1)">
                    <h2>Teste Seguro</h2>
                    <script>alert('xss')</script>
                    <foreignObject><div>hidden</div></foreignObject>
                    <svg xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink" xml:base="http://169.254.169.254/" onload="fetch('http://evil.example')" width="100" height="40" viewBox="0 0 100 40">
                        <color-profile name="p" xlink:href="http://127.0.0.1/p.icc"/>
                        <image xlink:href="http://127.0.0.1/img.png" width="10" height="10"/>
                        <font><font-face font-family="Test"/></font>
                        <rect width="100" height="40" fill="#1B2A4A"/>
                        <use xlink:href="https://evil.example/sprite.svg#x"/>
                    </svg>
                </section>
                """;

        String sanitized = generator.sanitizeToXhtml(maliciousHtml);
        assertThat(sanitized)
                .doesNotContain("<script")
                .doesNotContain("<foreignObject")
                .doesNotContain("<color-profile")
                .doesNotContain("<image")
                .doesNotContain("<font")
                .doesNotContain("xml:base")
                .doesNotContain("onclick")
                .doesNotContain("onload")
                .doesNotContain("169.254.169.254")
                .doesNotContain("127.0.0.1")
                .doesNotContain("evil.example")
                .contains("<rect width=\"100\" height=\"40\" fill=\"#1B2A4A\" />");

        byte[] pdf = generator.generateManualPdf(new ManualPdfInput(
                "Marca Segura",
                "Manual de Identidade",
                "1.0",
                "#1B2A4A",
                "#334E68",
                "#D97706",
                "#F8FAFC",
                "#0F172A",
                maliciousHtml
        ));
        assertThat(new String(pdf, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");
    }
}
