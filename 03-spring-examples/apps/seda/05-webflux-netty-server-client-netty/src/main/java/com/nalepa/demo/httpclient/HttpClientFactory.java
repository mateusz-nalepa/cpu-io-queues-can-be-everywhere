package com.nalepa.demo.httpclient;

import com.nalepa.demo.common.DummyLogger;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.boot.http.client.reactive.ReactorClientHttpConnectorBuilder;
import org.springframework.http.client.ReactorResourceFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.resources.LoopResources;

public class HttpClientFactory {

    @Component
    public static class HttpClientFactoryBean {

        private final WebClient.Builder webClientBuilder;
        private final ReactorClientHttpConnectorBuilder reactorClientHttpConnectorBuilder;
        private final MeterRegistry meterRegistry;

        public HttpClientFactoryBean(
                WebClient.Builder webClientBuilder,
                ReactorClientHttpConnectorBuilder reactorClientHttpConnectorBuilder,
                MeterRegistry meterRegistry
        ) {
            this.webClientBuilder = webClientBuilder;
            this.reactorClientHttpConnectorBuilder = reactorClientHttpConnectorBuilder;
            this.meterRegistry = meterRegistry;
        }

        public WebClient createWebClient() {
            return webClientBuilder
                    .filter((request, next) ->
                            next.exchange(request)
                                    .contextWrite(ctx -> {
                                        // executed on server thread
                                        String index = request.headers().getFirst(com.nalepa.demo.common.Constants.DUMMY_INDEX);
                                        if (index != null) {
                                            DummyLogger.log(this, "WORKAROUND: Index: " + index);
                                            return ctx;
                                        } else {
                                            return ctx;
                                        }
                                    })
                    )
                    .clientConnector(
                            reactorClientHttpConnectorBuilder
                                    .withReactorResourceFactory(createReactorResourceFactory())
                                    .build()
                    )
                    .build();
        }

        private ReactorResourceFactory createReactorResourceFactory() {
            ReactorResourceFactory factory = new ReactorResourceFactory();
            factory.setUseGlobalResources(false);
            factory.setLoopResources(LoopResources.create("custom-http-client"));
            return factory;
        }
    }
}