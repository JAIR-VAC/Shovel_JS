package com.kve.testsupport;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

/**
 * Runs Minecraft's registry bootstrap ({@code Bootstrap#bootStrap()}) once per test JVM, before any test
 * touches a class like {@code ItemStack} or {@code Items} that assumes {@code BuiltInRegistries} is
 * populated.
 * <p>
 * Without it, the first test that references {@code ItemStack} fails with "Not bootstrapped" from
 * {@code Bootstrap#checkBootstrapCalled()}, and every later one fails with {@code NoClassDefFoundError},
 * because the JVM permanently marks a class whose static initializer threw as erroneous (JLS 12.4.2). So
 * it must run before the very first touch in the suite.
 * <p>
 * Auto-detected via {@code src/test/resources/META-INF/services/org.junit.jupiter.api.extension.Extension}
 * + {@code junit-platform.properties}; no {@code @ExtendWith} needed on test classes.
 */
public class MinecraftBootstrapExtension implements BeforeAllCallback {

    private static volatile boolean bootstrapped = false;

    @Override
    public synchronized void beforeAll(ExtensionContext context) {
        if (bootstrapped) return;
        SharedConstants.tryDetectVersion();
        try {
            Bootstrap.bootStrap();
        } catch (ExceptionInInitializerError e) {
            Bootstrap.checkBootstrapCalled(() -> "MinecraftBootstrapExtension");
        }
        bootstrapped = true;
    }
}
