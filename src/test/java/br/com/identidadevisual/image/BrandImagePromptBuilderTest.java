package br.com.identidadevisual.image;

import br.com.identidadevisual.image.BrandImagePromptBuilder.PromptContext;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BrandImagePromptBuilderTest {

    private final BrandImagePromptBuilder builder = new BrandImagePromptBuilder();

    @Test
    void shouldBuildSpecializedLogoPromptWithReferenceFidelity() {
        String prompt = builder.build(new PromptContext(
                BrandAssetType.LOGO_HORIZONTAL_DARK,
                "Rocha Consultoria",
                "Geometric monogram paired with architectural sans wordmark",
                "#060D1A, #38BDF8, #F8FAFC",
                "dark",
                0,
                "Corporate precision",
                "neon gradients, 3D mockups",
                true
        ));

        assertThat(prompt)
                .contains("HORIZONTAL BRAND LOGO")
                .contains("Rocha Consultoria")
                .contains("#060D1A, #38BDF8, #F8FAFC")
                .contains("Reuse the EXACT symbol/mark from the provided reference image")
                .contains("0px corners")
                .contains("Strictly avoid: neon gradients, 3D mockups");
    }

    @Test
    void shouldBuildMinimalistIconPromptWithoutText() {
        String prompt = builder.build(new PromptContext(
                BrandAssetType.ICON,
                "Brasa & Grao",
                "Coffee bean geometric outline",
                "#14342B, #9E532C",
                "light",
                6,
                null,
                null,
                false
        ));

        assertThat(prompt)
                .contains("minimalist UI BRAND ICON")
                .contains("NO text, NO letters, NO labels inside the icon")
                .contains("light background")
                .contains("6px");
    }

    @Test
    void shouldBuildBannerAndVisualDirectionPrompts() {
        String ogPrompt = builder.build(new PromptContext(
                BrandAssetType.BANNER_OG,
                "Rocha Tech",
                "Executive architectural technology banner",
                "#060D1A, #38BDF8",
                "dark",
                0,
                null,
                null,
                false
        ));
        String visualPrompt = builder.build(new PromptContext(
                BrandAssetType.BRAND_VISUAL,
                "Rocha Tech",
                "Authentic engineering workspace with natural lighting",
                "#060D1A, #38BDF8",
                "dark",
                null,
                null,
                "stock clichés",
                false
        ));

        assertThat(ogPrompt).contains("OpenGraph / LinkedIn brand banner").contains("16:9");
        assertThat(visualPrompt).contains("authentic editorial brand photography").contains("No cheesy stock poses");
    }
}
