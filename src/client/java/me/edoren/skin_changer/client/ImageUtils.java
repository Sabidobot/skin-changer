package me.edoren.skin_changer.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.world.entity.player.PlayerModelType;

public class ImageUtils {

    /** WIDE (classic, 4px arms) or SLIM (3px arms), detected from the image. */
    public static PlayerModelType judgeSkinType(NativeImage image) {
        int w = image.getWidth();
        int h = image.getHeight();
        if (w == h * 2)
            return PlayerModelType.WIDE; // legacy 64x32 skins are always classic
        if (w == h) {
            int r = Math.max(w / 64, 1);
            if (((image.getPixel(55 * r, 20 * r) & 0xFF000000) >>> 24) == 0)
                return PlayerModelType.SLIM;
            return PlayerModelType.WIDE;
        }
        return null;
    }

    /**
     * Converts legacy 64x32 skins to the modern 64x64 layout and fixes alpha on opaque areas,
     * like vanilla's skin processing. Returns a NEW image (caller closes the input) or the input on failure.
     */
    @SuppressWarnings("PointlessArithmeticExpression")
    public static NativeImage legacyFilter(NativeImage input) {
        NativeImage output = null;
        try {
            int w = input.getWidth();
            int h = input.getHeight();
            if (w != h && w != h * 2) return input;

            output = new NativeImage(w, w, true);
            int r = Math.max(w / 64, 1);
            boolean f = w == h * 2;
            output.copyFrom(input);
            if (f) {
                output.fillRect(0 * r, 32 * r, 64 * r, 32 * r, 0);
                output.copyRect(4 * r, 16 * r, 16 * r, 32 * r, 4 * r, 4 * r, true, false);
                output.copyRect(8 * r, 16 * r, 16 * r, 32 * r, 4 * r, 4 * r, true, false);
                output.copyRect(0 * r, 20 * r, 24 * r, 32 * r, 4 * r, 12 * r, true, false);
                output.copyRect(4 * r, 20 * r, 16 * r, 32 * r, 4 * r, 12 * r, true, false);
                output.copyRect(8 * r, 20 * r, 8 * r, 32 * r, 4 * r, 12 * r, true, false);
                output.copyRect(12 * r, 20 * r, 16 * r, 32 * r, 4 * r, 12 * r, true, false);
                output.copyRect(44 * r, 16 * r, -8 * r, 32 * r, 4 * r, 4 * r, true, false);
                output.copyRect(48 * r, 16 * r, -8 * r, 32 * r, 4 * r, 4 * r, true, false);
                output.copyRect(40 * r, 20 * r, 0 * r, 32 * r, 4 * r, 12 * r, true, false);
                output.copyRect(44 * r, 20 * r, -8 * r, 32 * r, 4 * r, 12 * r, true, false);
                output.copyRect(48 * r, 20 * r, -16 * r, 32 * r, 4 * r, 12 * r, true, false);
                output.copyRect(52 * r, 20 * r, -8 * r, 32 * r, 4 * r, 12 * r, true, false);
            }

            setAreaOpaque(output, 0 * r, 0 * r, 32 * r, 16 * r);
            if (f)
                setAreaTransparent(output, 32 * r, 0 * r, 64 * r, 32 * r);
            setAreaOpaque(output, 0 * r, 16 * r, 64 * r, 32 * r);
            setAreaOpaque(output, 16 * r, 48 * r, 48 * r, 64 * r);
            return output;
        } catch (Throwable t) {
            if (output != null) output.close();
            return input;
        }
    }

    private static void setAreaOpaque(NativeImage image, int x, int y, int width, int height) {
        for (int i = x; i < width; i++)
            for (int j = y; j < height; j++)
                image.setPixel(i, j, image.getPixel(i, j) | 0xFF000000);
    }

    private static void setAreaTransparent(NativeImage image, int x, int y, int width, int height) {
        for (int i = x; i < width; i++)
            for (int j = y; j < height; j++)
                if ((image.getPixel(i, j) >> 24 & 0xFF) < 128)
                    return;

        for (int l = x; l < width; l++)
            for (int i1 = y; i1 < height; i1++)
                image.setPixel(l, i1, image.getPixel(l, i1) & 0xFFFFFF);
    }
}
