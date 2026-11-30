package com.happytails.adoption.enums;

import java.util.Arrays;
import java.util.Optional;

public enum PhotoType {
  JPEG("image/jpeg", ".jpg"),
  PNG("image/png", ".png"),
  WEBP("image/webp", ".webp");

  private final String contentType;
  private final String extension;

  PhotoType(String contentType, String extension) {
    this.contentType = contentType;
    this.extension = extension;
  }

  public String getContentType() {
    return contentType;
  }

  public String getExtension() {
    return extension;
  }

  public static Optional<PhotoType> detect(byte[] bytes) {
    return Arrays.stream(values()).filter(type -> type.matches(bytes)).findFirst();
  }

  private boolean matches(byte[] b) {
    return switch (this) {
      case JPEG -> startsWith(b, 0, 0xFF, 0xD8, 0xFF);
      case PNG -> startsWith(b, 0, 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A);
      case WEBP -> startsWith(b, 0, 'R', 'I', 'F', 'F') && startsWith(b, 8, 'W', 'E', 'B', 'P');
    };
  }

  private static boolean startsWith(byte[] bytes, int offset, int... expected) {
    if (bytes.length < offset + expected.length) {
      return false;
    }
    for (int i = 0; i < expected.length; i++) {
      if ((bytes[offset + i] & 0xFF) != expected[i]) {
        return false;
      }
    }
    return true;
  }
}
