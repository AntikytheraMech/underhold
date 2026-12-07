import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;

/**
 * javac replacement for environments with a JRE that ships the jdk.compiler module but no javac binary.
 * Usage: java dev/JavaRun.java <javac arguments>
 */
public class JavaRun {
    public static void main(String[] args) {
        JavaCompiler c = ToolProvider.getSystemJavaCompiler();
        if (c == null) {
            System.err.println("JavaRun: no system Java compiler (install a JDK)");
            System.exit(2);
        }
        System.exit(c.run(null, null, null, args));
    }
}
