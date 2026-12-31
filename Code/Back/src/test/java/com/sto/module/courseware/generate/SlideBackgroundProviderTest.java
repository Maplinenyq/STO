package com.sto.module.courseware.generate;

import org.apache.poi.sl.usermodel.PictureData;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SlideBackgroundProviderTest {

    @Test
    void shouldLoadAllPresetBackgrounds() {
        SlideBackgroundProvider provider = new SlideBackgroundProvider();

        for (int theme = 0; theme < 6; theme++) {
            for (boolean cover : new boolean[]{false, true}) {
                byte[] data = provider.load(theme, cover);
                assertThat(data).as("theme=%d cover=%s", theme, cover).isNotNull();
                assertThat(data.length).isGreaterThan(1024);
                assertThat(SlideBackgroundProvider.pictureType(data)).isEqualTo(PictureData.PictureType.JPEG);
            }
        }
    }

    @Test
    void shouldReturnNullForUnknownTheme() {
        SlideBackgroundProvider provider = new SlideBackgroundProvider();

        assertThat(provider.load(-1, false)).isNull();
        assertThat(provider.load(99, true)).isNull();
    }
}
