package com.hd.lab.face.service;

import org.junit.jupiter.api.Test;
import java.security.SecureRandom;
import java.util.Base64;
import static org.assertj.core.api.Assertions.assertThat;

class FaceEmbeddingCipherTest {
    @Test void encryptsWithRandomAesGcmNonceAndDecrypts(){
        byte[] key=new byte[32];new SecureRandom().nextBytes(key);FaceEmbeddingCipher cipher=new FaceEmbeddingCipher(Base64.getEncoder().encodeToString(key));
        String first=cipher.encrypt("[0.1,0.2]"),second=cipher.encrypt("[0.1,0.2]");
        assertThat(first).startsWith("v1:").isNotEqualTo(second);assertThat(cipher.decrypt(first)).isEqualTo("[0.1,0.2]");
    }
}
