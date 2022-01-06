use std::collections::HashMap;
use serde::{Serialize, Deserialize};
use serde_json;
use std::fs;

use actix_files::NamedFile;
use actix_web::{HttpRequest, Result};
use std::path::PathBuf;
use actix_web::{web, App, HttpServer};
use actix_web::client::Client;


#[derive(Serialize, Deserialize)]
struct UnveilRequest {
	client: String,
	responder: String,
	items: Vec<String>,
}

#[derive(Serialize, Deserialize)]
struct UnveilRequestToServer {
	client: String,
	items: Vec<String>,
}

fn load_public_keys() -> std::io::Result<HashMap<String, String>> {
	let json_text = fs::read_to_string("publickeys.json")?;
	let json: HashMap<String, String> = serde_json::from_str(&json_text)?;
	Ok(json)
}

async fn index(_req: HttpRequest) -> Result<NamedFile> {
    Ok(NamedFile::open("dashboard.html")?)
}

async fn unveil(keys: web::Data<HashMap<String, String>>, req: web::Json<UnveilRequest>) -> Result<web::Bytes> {
    let url = keys.get(&req.responder).unwrap();

    let to_server = UnveilRequestToServer {
        client: req.client.clone(),
        items: req.items.clone(),
    };

    let client = Client::new();
    let response = client.post(url)
        .send_json(&to_server)
        .await;

    let bodydata = response.unwrap().body().await.unwrap();
    Ok(bodydata)
}

#[actix_web::main]
async fn main() -> std::io::Result<()> {
    HttpServer::new(|| {
        let public_keys = load_public_keys().expect("could not find publickeys.json");
        App::new()
            .data(public_keys) 
            .route("/", web::get().to(index))
		    .route("/unveil", web::post().to(unveil))
    })
        .bind("127.0.0.1:3000")?
        .run()
        .await
}
