use reqwest;
use serde::{Deserialize, Serialize};
use std::collections::HashMap;
use std::fs;
use warp::http::Response;
use warp::Filter;

#[derive(Debug, Clone)]
struct Responders {
    keys: HashMap<String, String>,
}

#[derive(Serialize, Deserialize, Debug)]
struct UnveilRequest {
    responder: String,
    client: String,
    items: Vec<String>,
}

#[derive(Serialize, Deserialize, Debug)]
struct ToResponderUnveilRequest {
    client: String,
    items: Vec<String>,
}

#[derive(Debug)]
struct Nope {}

impl warp::reject::Reject for Nope {}

fn load_responders() -> std::io::Result<Responders> {
    let json_data = fs::read_to_string("publickeys.json")?;
    let keys: HashMap<String, String> = serde_json::from_str(&json_data)?;
    Ok(Responders { keys })
}

async fn handle_unveil(
    client: reqwest::Client,
    responders: std::sync::Arc<Responders>,
    req: UnveilRequest,
) -> Result<impl warp::Reply, warp::Rejection> {
    let maybe_url = responders.keys.get(&req.responder);
    if maybe_url.is_none() {
        return Response::builder()
            .header("content-type", "plain/text")
            .body("".to_string())
            .map_err(|_| warp::reject::custom(Nope {}));
    }
    let url = responders.keys.get(&req.responder).unwrap();
    let bla = ToResponderUnveilRequest {
        client: req.client,
        items: req.items,
    };
    let resp = client
        .post(url)
        .json(&bla)
        .send()
        .await
        .map_err(|_| warp::reject::custom(Nope {}))?
        .text()
        .await
        .map_err(|_| warp::reject::custom(Nope {}))?;

    Response::builder()
        .header("content-type", "plain/text")
        .body(resp)
        .map_err(|_| warp::reject::custom(Nope {}))
}

#[tokio::main]
async fn main() {
    let responders = std::sync::Arc::new(load_responders().unwrap());
    let client = reqwest::Client::new();

    let dashboard = warp::get()
        .and(warp::path::end())
        .and(warp::fs::file("./dashboard.html"));

    let refmap = warp::any().map(move || responders.clone());

    let refclient = warp::any().map(move || client.clone());

    let unveil = warp::post()
        .and(warp::path("unveil"))
        .and(refclient)
        .and(refmap)
        .and(warp::body::json())
        .and_then(handle_unveil);

    let routes = dashboard.or(unveil);

    warp::serve(routes).run(([127, 0, 0, 1], 3000)).await;
}
