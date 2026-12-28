import javax.imageio.ImageIO;
import java.io.File;
public class ImageSize { public static void main(String[] a) throws Exception { var i=ImageIO.read(new File(a[0])); System.out.println(i.getWidth()+"x"+i.getHeight()); }}
