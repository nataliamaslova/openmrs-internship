package org.openmrs.testing.config;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class Config {
    private static final Config INSTANCE = new Config();
    private final Properties properties = new Properties();

    private Config() {
        try (InputStream input = Config.class.getClassLoader().getResourceAsStream("config.properties")) {
            if (input == null) {
                throw new FileNotFoundException("config.properties not found in resources");
            }
            properties.load(input);
        } catch (IOException e) {
            throw new RuntimeException("Fail to load config.properties", e);
        }
        // Загружаем локальные настройки поверх общих
        try (InputStream localInput = Config.class.getClassLoader()
                .getResourceAsStream("config.local.properties")) {

            if (localInput != null) {
                properties.load(localInput);
            }

        } catch (IOException e) {
            throw new RuntimeException(
                    "Fail to load config.local.properties", e
            );
        }
    }


    public static String getProperty(String key) {
        return System.getProperty(key, INSTANCE.properties.getProperty(key));
    }

}
