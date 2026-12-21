package com.jpprade.jcgmtosvg.extension;

import java.awt.Image;
import java.awt.image.RenderedImage;
import java.util.Base64;

import net.sf.jcgm.core.OriginalJpegImage;
import org.apache.batik.svggen.ImageHandlerBase64Encoder;
import org.apache.batik.svggen.SVGGeneratorContext;
import org.apache.batik.svggen.SVGGraphics2DIOException;
import org.w3c.dom.Element;

/**
 * Embeds original CGM JPEG tiles while keeping Batik's PNG handling for other images.
 * Install with {@code context.setImageHandler(new OriginalJpegImageHandler())}.
 *
 * @author DIAA
 * @since 16.Dec.2026
 */
public final class OriginalJpegImageHandler extends ImageHandlerBase64Encoder {
	@Override
	public void handleHREF(Image image, Element element, SVGGeneratorContext context)
			throws SVGGraphics2DIOException {
		if (image instanceof OriginalJpegImage jpeg) {
			embedJpeg(jpeg, element);
		} else {
			super.handleHREF(image, element, context);
		}
	}

	@Override
	public void handleHREF(RenderedImage image, Element element, SVGGeneratorContext context)
			throws SVGGraphics2DIOException {
		if (image instanceof OriginalJpegImage jpeg) {
			embedJpeg(jpeg, element);
		} else {
			super.handleHREF(image, element, context);
		}
	}

	private static void embedJpeg(OriginalJpegImage image, Element element) {
		element.setAttributeNS("http://www.w3.org/1999/xlink", "xlink:href",
				"data:image/jpeg;base64," + Base64.getEncoder().encodeToString(image.getJpegBytes()));
	}
}
