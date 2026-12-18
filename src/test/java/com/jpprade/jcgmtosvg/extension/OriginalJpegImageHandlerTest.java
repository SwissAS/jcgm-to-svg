package com.jpprade.jcgmtosvg.extension;

import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.Base64;

import javax.imageio.ImageIO;

import net.sf.jcgm.core.OriginalJpegImage;
import org.apache.batik.anim.dom.SVGDOMImplementation;
import org.apache.batik.svggen.SVGGeneratorContext;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class OriginalJpegImageHandlerTest {
	/**
	 * Both Graphics2D image entry points must retain the exact original JPEG bytes.
	 */
	@Test
	void shouldPreserveBytesWhenDrawingJpeg() throws Exception {
		assertPreservedJpeg(false);
	}

	/**
	 * Rendered-image drawing must also preserve the exact original JPEG bytes.
	 */
	@Test
	void shouldPreserveBytesWhenDrawingRenderedJpeg() throws Exception {
		assertPreservedJpeg(true);
	}

	/**
	 * Checks JPEG bytes, dimensions and transform through the selected drawing API.
	 */
	private static void assertPreservedJpeg(boolean renderedImage) throws Exception {
		// given
		var pixels = new BufferedImage(8, 6, BufferedImage.TYPE_INT_RGB);
		var output = new ByteArrayOutputStream();
		assertTrue(ImageIO.write(pixels, "jpeg", output));
		var bytes = output.toByteArray();
		var image = new OriginalJpegImage(pixels, bytes);
		var graphics = createGraphics(true);
		var transform = new AffineTransform(2, 0, 0, -3, 4, 20);
		var baseline = createGraphics(false);
		if (renderedImage) {
			baseline.drawRenderedImage(image, transform);
		} else {
			baseline.drawImage(image, transform, null);
		}
		var baselineRoot = baseline.getRoot();

		// when
		if (renderedImage) {
			graphics.drawRenderedImage(image, transform);
		} else {
			graphics.drawImage(image, transform, null);
		}

		// then
		var root = graphics.getRoot();
		var element = (org.w3c.dom.Element) root.getElementsByTagName("image").item(0);
		var href = element.getAttributeNS("http://www.w3.org/1999/xlink", "href");
		assertEquals("data:image/jpeg;base64," + Base64.getEncoder().encodeToString(bytes), href);
		assertEquals("8", element.getAttribute("width"));
		assertEquals("6", element.getAttribute("height"));
		var baselineImage = (org.w3c.dom.Element) baselineRoot.getElementsByTagName("image").item(0);
		baselineImage.setAttributeNS("http://www.w3.org/1999/xlink", "xlink:href", href);
		assertEquals(serialize(baselineRoot), serialize(root));
	}

	/**
	 * Ordinary images still use the existing PNG encoder when passthrough is enabled.
	 */
	@Test
	void shouldEmbedPngWhenImageHasNoOriginalJpeg() {
		// given
		var image = new BufferedImage(8, 6, BufferedImage.TYPE_INT_ARGB);
		var graphics = createGraphics(true);

		// when
		graphics.drawImage(image, new AffineTransform(), null);

		// then
		var element = (org.w3c.dom.Element) graphics.getRoot().getElementsByTagName("image").item(0);
		assertTrue(element.getAttributeNS("http://www.w3.org/1999/xlink", "href")
				.startsWith("data:image/png;base64,"));
	}

	/**
	 * Retained JPEG metadata must not change the default PNG output.
	 */
	@Test
	void shouldEmbedPngWhenPassthroughDisabled() {
		// given
		var image = new OriginalJpegImage(new BufferedImage(8, 6, BufferedImage.TYPE_INT_RGB),
				new byte[] {1, 2, 3});
		var graphics = createGraphics(false);

		// when
		graphics.drawImage(image, new AffineTransform(), null);

		// then
		var element = (org.w3c.dom.Element) graphics.getRoot().getElementsByTagName("image").item(0);
		assertTrue(element.getAttributeNS("http://www.w3.org/1999/xlink", "href")
				.startsWith("data:image/png;base64,"));
	}

	/**
	 * Neither the constructor input nor returned encoded bytes may mutate retained data.
	 */
	@Test
	void shouldCopyBytesWhenOriginalJpegRetained() {
		// given
		var bytes = new byte[] {1, 2, 3};
		var image = new OriginalJpegImage(new BufferedImage(8, 6, BufferedImage.TYPE_INT_RGB), bytes);
		bytes[0] = 9;

		// when
		var returned = image.getJpegBytes();
		returned[1] = 9;

		// then
		assertArrayEquals(new byte[] {1, 2, 3}, image.getJpegBytes());
	}

	/**
	 * Builds a clipped, translucent drawing context to check unchanged SVG geometry.
	 */
	private static SVGGraphics2DHS createGraphics(boolean preserveJpeg) {
		var document = SVGDOMImplementation.getDOMImplementation()
				.createDocument("http://www.w3.org/2000/svg", "svg", null);
		var context = SVGGeneratorContext.createDefault(document);
		if (preserveJpeg) {
			context.setImageHandler(new OriginalJpegImageHandler());
		}
		var graphics = new SVGGraphics2DHS(context, false);
		graphics.setClip(new java.awt.Rectangle(1, 1, 4, 3));
		graphics.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, 0.5f));
		return graphics;
	}

	private static String serialize(org.w3c.dom.Element element) throws Exception {
		var writer = new java.io.StringWriter();
		javax.xml.transform.TransformerFactory.newInstance().newTransformer().transform(
				new javax.xml.transform.dom.DOMSource(element),
				new javax.xml.transform.stream.StreamResult(writer));
		return writer.toString();
	}
}
