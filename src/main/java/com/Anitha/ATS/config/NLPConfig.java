package com.Anitha.ATS.config;


import opennlp.tools.postag.POSModel;
import opennlp.tools.postag.POSTaggerME;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.InputStream;

@Configuration
public class NLPConfig {

    @Bean
    public POSTaggerME posTagger() throws Exception {

        InputStream modelStream =
                getClass()
                        .getClassLoader()
                        .getResourceAsStream("models/en-pos-maxent.bin");

        if (modelStream == null) {
            throw new RuntimeException("Model not found");
        }

        POSModel model = new POSModel(modelStream);

        return new POSTaggerME(model);
    }
}