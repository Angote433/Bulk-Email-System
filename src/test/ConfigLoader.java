package test;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/*
reads config.properties
 */

public class ConfigLoader {

    private Properties properties;
    /*
    Constructor - loads config file,
     */
    public ConfigLoader(String configFilePath)throws IOException{
        this.properties = new Properties();
        //reading the config.properties fles
        try(InputStream input = new FileInputStream(configFilePath)){
            properties.load(input);//loads into memory.
        }
    }

    //AWS   Configuration getters.

    public String getAwsAccessKey(){
        return properties.getProperty("aws.access.key");
    }
    public String getAwsSecretKey() {
        return properties.getProperty("aws.secret.key");
    }

    public String getAwsRegion() {
        return properties.getProperty("aws.region", "us-east-1");
        // If aws.region not found, default to "us-east-1"
    }

    public String getAwsSesFromEmail() {
        return properties.getProperty("aws.ses.from.email");
    }

    //Database configuration geters
    public String getDbUrl(){
        return properties.getProperty("db.url");
    }
    public String getDbUsername() {
        return properties.getProperty("db.username");
    }

    public String getDbPassword() {
        return properties.getProperty("db.password");
    }

    public String getDbDriver() {
        return properties.getProperty("db.driver", "com.mysql.cj.jdbc.Driver");
        // Default to MySQL driver if not specified
    }

    //Bulk email configuration getters
    public int getThreadPoolSize() {
        String value = properties.getProperty("bulk.email.thread.pool.size", "5");
        return Integer.parseInt(value);
        // Default: 5 threads
    }
    public int getBatchSize() {
        String value = properties.getProperty("bulk.email.batch.size", "50");
        return Integer.parseInt(value);
        // Default: 50 emails per batch
    }

    public int getDelayBetweenBatchesMs() {
        String value = properties.getProperty("bulk.email.delay.between.batches.ms", "1000");
        return Integer.parseInt(value);
        // Default: 1000ms (1 second)
    }

    public int getMaxRetryAttempts() {
        String value = properties.getProperty("bulk.email.max.retry.attempts", "3");
        return Integer.parseInt(value);
        // Default: 3 retry attempts
    }

    //get any property by key
    public String getProperty(String key) {
        return properties.getProperty(key);
    }

    //Get property with default value if not found
    public String getProperty(String key, String defaultValue) {
        return properties.getProperty(key, defaultValue);
    }






}
