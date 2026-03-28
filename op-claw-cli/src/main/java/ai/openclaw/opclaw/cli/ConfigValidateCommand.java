package ai.openclaw.opclaw.cli;

import ai.openclaw.opclaw.adapter.openai.OpenAiProviderProperties;
import ai.openclaw.opclaw.app.config.OpClawProperties;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.concurrent.Callable;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.core.env.MutablePropertySources;
import org.springframework.core.env.PropertiesPropertySource;
import org.springframework.core.env.PropertySourcesPropertyResolver;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.io.FileSystemResource;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

@Command(name = "config-validate", description = "Load a local config file and validate Spring-bound properties.")
public class ConfigValidateCommand implements Callable<Integer> {
    @Option(names = {"-f", "--file"}, description = "Path to the config file.", defaultValue = "application.yml")
    private Path file;

    @Override
    public Integer call() {
        Path absoluteFile = file.toAbsolutePath();
        if (!Files.exists(absoluteFile) || !Files.isReadable(absoluteFile)) {
            System.err.println("Config file is missing or unreadable: " + absoluteFile);
            return 1;
        }

        try {
            Properties properties = resolveProperties(loadProperties(absoluteFile));
            Binder binder = new Binder(org.springframework.boot.context.properties.source.ConfigurationPropertySources
                    .from(new org.springframework.core.env.PropertiesPropertySource("config-validate", properties)));

            OpClawProperties opClawProperties = new OpClawProperties();
            binder.bind("opclaw", org.springframework.boot.context.properties.bind.Bindable.ofInstance(opClawProperties));
            opClawProperties.validate();

            OpenAiProviderProperties openAiProviderProperties = new OpenAiProviderProperties();
            binder.bind(
                    "opclaw.models.providers.openai",
                    org.springframework.boot.context.properties.bind.Bindable.ofInstance(openAiProviderProperties));
            openAiProviderProperties.validate();

            System.out.println("Config file is valid: " + absoluteFile);
            return 0;
        } catch (RuntimeException exception) {
            System.err.println("Config validation failed: " + rootMessage(exception));
            return 1;
        } catch (IOException exception) {
            System.err.println("Config validation failed: " + exception.getMessage());
            return 1;
        }
    }

    private Properties loadProperties(Path absoluteFile) throws IOException {
        String fileName = absoluteFile.getFileName().toString().toLowerCase();
        if (fileName.endsWith(".yml") || fileName.endsWith(".yaml")) {
            YamlPropertiesFactoryBean factoryBean = new YamlPropertiesFactoryBean();
            factoryBean.setResources(new FileSystemResource(absoluteFile));
            Properties properties = factoryBean.getObject();
            return properties == null ? new Properties() : properties;
        }

        Properties properties = new Properties();
        try (InputStream inputStream = Files.newInputStream(absoluteFile)) {
            properties.load(inputStream);
        }
        return properties;
    }

    private Properties resolveProperties(Properties rawProperties) {
        MutablePropertySources propertySources = new MutablePropertySources();
        StandardEnvironment standardEnvironment = new StandardEnvironment();
        propertySources.addLast(new PropertiesPropertySource("config-validate", rawProperties));
        standardEnvironment.getPropertySources().forEach(propertySources::addLast);

        PropertySourcesPropertyResolver resolver = new PropertySourcesPropertyResolver(propertySources);
        Properties resolvedProperties = new Properties();
        for (String propertyName : rawProperties.stringPropertyNames()) {
            resolvedProperties.setProperty(propertyName, resolver.resolvePlaceholders(rawProperties.getProperty(propertyName)));
        }
        return resolvedProperties;
    }

    private String rootMessage(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null) {
            current = current.getCause();
        }
        return current.getMessage() == null ? current.getClass().getSimpleName() : current.getMessage();
    }
}