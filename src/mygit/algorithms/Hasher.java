package mygit.algorithms;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.nio.charset.StandardCharsets;

public class Hasher {

    private Hasher() {
    }

    public static String hash(String text) {

        return hash(text.getBytes(StandardCharsets.UTF_8));
    }

    public static String hash(byte[] data) {

        try {

            MessageDigest digest = MessageDigest.getInstance("SHA-1");

            byte[] result = digest.digest(data);

            return toHex(result);

        } catch (NoSuchAlgorithmException e) {

            throw new IllegalStateException("SHA-1 is not available.", e);
        }
    }

    private static String toHex(byte[] data) {

        StringBuilder hex = new StringBuilder();

        for (byte b : data) {

            int value = b & 255;

            //می خواهیم طول رشته هش همیشه 40 باشد برای همین بایت های کوچتر از 16 را دو رقمی می نویسم رقم اول را صفر می ذاریم

            if (value < 16) {
                hex.append("0");
            }

            hex.append(Integer.toHexString(value));
        }

        return hex.toString();
    }
}