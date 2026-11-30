package com.happytails.adoption.enums;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class PhotoTypeTest {

  @Test
  void recognisesJpegPngAndWebpByTheirFirstBytes() {
    byte[] jpeg = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x00};
    byte[] png = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};
    byte[] webp = {'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P'};

    assertEquals(Optional.of(PhotoType.JPEG), PhotoType.detect(jpeg));
    assertEquals(Optional.of(PhotoType.PNG), PhotoType.detect(png));
    assertEquals(Optional.of(PhotoType.WEBP), PhotoType.detect(webp));
  }

  @Test
  void rejectsOtherFilesEvenWithAnImageName() {
    assertTrue(PhotoType.detect("%PDF-1.7".getBytes()).isEmpty());
    assertTrue(PhotoType.detect("GIF89a".getBytes()).isEmpty());
    assertTrue(PhotoType.detect(new byte[0]).isEmpty());
    assertTrue(PhotoType.detect(new byte[] {(byte) 0xFF}).isEmpty());
  }
}
