package com.example.starter;

import io.vertx.core.AbstractVerticle;
import io.vertx.core.Promise;
import io.vertx.core.Vertx;
import io.vertx.core.json.Json;

public class MainVerticle extends AbstractVerticle {

  public static void main(String[] args) {
    Vertx vertx = Vertx.vertx();
    vertx.deployVerticle(new MainVerticle());
  }

  @Override
  public void start(Promise<Void> startPromise) {
    vertx.createHttpServer().requestHandler(req -> req.body()
      .map(buffer -> Json.decodeValue(buffer, UnveilRequest.class))
      .map(Crypto::unveil)
      .compose(buffer ->
        req.response()
          .setStatusCode(200)
          .putHeader("content-type", "text/plain")
          .putHeader("content-length", String.valueOf(buffer.length()))
          .end(buffer)
      ).onFailure(throwable -> {
        throwable.printStackTrace();
        req.response().setStatusCode(500).end();
      })
    ).listen(3031, http -> {
      if (http.succeeded()) {
        startPromise.complete();
        System.out.println("HTTP server started on port 3031");
      } else {
        startPromise.fail(http.cause());
      }
    });
  }
}
