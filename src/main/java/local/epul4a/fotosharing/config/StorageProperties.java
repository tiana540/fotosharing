package local.epul4a.fotosharing.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "storage")
public record StorageProperties(@DefaultValue("storage") String location) {}