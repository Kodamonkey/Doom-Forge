package dev.doomforge.hidden;

import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.LongSupplier;
import java.util.function.Supplier;
import net.neoforged.fml.loading.FMLConfig;
import net.neoforged.neoforgespi.earlywindow.GraphicsBootstrapper;
import net.neoforged.neoforgespi.earlywindow.ImmediateWindowProvider;
import org.lwjgl.glfw.GLFW;

/**
 * The window of the robot's game, which nobody ever sees. Whoever is using the computer meanwhile keeps their cursor
 * and their keyboard: a window that is not shown is never given the focus, and without it Minecraft cannot take the
 * mouse. Only in the runs that play by themselves (build.gradle), and before any mod is loaded.
 */
public final class HiddenWindow implements GraphicsBootstrapper, ImmediateWindowProvider {
    private static final String NAME = "doomforge_hidden";

    /** What the loader does when it has no window of its own to show while it loads. */
    private final ImmediateWindowProvider plain;

    public HiddenWindow() throws ReflectiveOperationException {
        var made = Class.forName("net.neoforged.fml.loading.ImmediateWindowHandler$DummyProvider").getDeclaredConstructor();
        made.setAccessible(true);
        plain = (ImmediateWindowProvider) made.newInstance();
    }

    @Override
    public String name() {
        return NAME;
    }

    /** Called before the loader looks up in its settings which window it is to open. */
    @Override
    public void bootstrap(String[] arguments) {
        FMLConfig.updateConfig(FMLConfig.ConfigValue.EARLY_WINDOW_CONTROL, true);
        FMLConfig.updateConfig(FMLConfig.ConfigValue.EARLY_WINDOW_PROVIDER, NAME);
    }

    @Override
    public long setupMinecraftWindow(IntSupplier width, IntSupplier height, Supplier<String> title, LongSupplier monitor) {
        GLFW.glfwWindowHint(GLFW.GLFW_VISIBLE, GLFW.GLFW_FALSE);
        GLFW.glfwWindowHint(GLFW.GLFW_FOCUSED, GLFW.GLFW_FALSE);
        GLFW.glfwWindowHint(GLFW.GLFW_FOCUS_ON_SHOW, GLFW.GLFW_FALSE);
        return plain.setupMinecraftWindow(width, height, title, monitor);
    }

    @Override
    public Runnable initialize(String[] arguments) {
        return plain.initialize(arguments);
    }

    @Override
    public void updateFramebufferSize(IntConsumer width, IntConsumer height) {
        plain.updateFramebufferSize(width, height);
    }

    @Override
    public boolean positionWindow(Optional<Object> monitor, IntConsumer width, IntConsumer height, IntConsumer x, IntConsumer y) {
        return plain.positionWindow(monitor, width, height, x, y);
    }

    @Override
    public <T> Supplier<T> loadingOverlay(Supplier<?> game, Supplier<?> reload, Consumer<Optional<Throwable>> failed, boolean fade) {
        return plain.loadingOverlay(game, reload, failed, fade);
    }

    @Override
    public void updateModuleReads(ModuleLayer layer) {
        plain.updateModuleReads(layer);
    }

    @Override
    public void periodicTick() {
        plain.periodicTick();
    }

    @Override
    public String getGLVersion() {
        return plain.getGLVersion();
    }

    @Override
    public void crash(String message) {
        plain.crash(message);
    }
}
