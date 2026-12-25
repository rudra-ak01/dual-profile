package dev.rudra.portfolio.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MediaDetectionTest {

    private static byte[] bytes(int... values) {
        byte[] b = new byte[Math.max(values.length, 16)];
        for (int i = 0; i < values.length; i++) {
            b[i] = (byte) values[i];
        }
        return b;
    }

    @Test
    void detectsSupportedFormatsByMagicBytes() {
        assertThat(MediaStorageService.detect(bytes(0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A))).isPresent();
        assertThat(MediaStorageService.detect(bytes(0xFF, 0xD8, 0xFF, 0xE0))).isPresent();
        assertThat(MediaStorageService.detect(bytes('G', 'I', 'F', '8', '9', 'a'))).isPresent();
        assertThat(MediaStorageService.detect(bytes('R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P'))).isPresent();
    }

    @Test
    void rejectsEverythingElse() {
        assertThat(MediaStorageService.detect("<svg xmlns='http://www.w3.org/2000/svg'/>".getBytes())).isEmpty();
        assertThat(MediaStorageService.detect("<?php system($_GET['c']); ?>".getBytes())).isEmpty();
        assertThat(MediaStorageService.detect(bytes('P', 'K', 3, 4))).isEmpty();
        assertThat(MediaStorageService.detect(new byte[0])).isEmpty();
    }

    @Test
    void storedNamePatternOnlyAllowsGeneratedNames() {
        assertThat(MediaStorageService.STORED_NAME.matcher("0123456789abcdef0123456789abcdef.png").matches()).isTrue();
        assertThat(MediaStorageService.STORED_NAME.matcher("../etc/passwd").matches()).isFalse();
        assertThat(MediaStorageService.STORED_NAME.matcher("0123456789abcdef0123456789abcdef.svg").matches()).isFalse();
    }
}
