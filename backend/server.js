const express = require('express');
const bodyParser = require('body-parser');
const axios = require('axios');
const fs = require('fs');

// This is a map from a responder's publickey -> to a URL.
const responders = JSON.parse(fs.readFileSync('publickeys.json'));

const app = express();

app.use(bodyParser.json());

app.get('/', (req, res) => {
    res.sendFile('dashboard.html', { root: __dirname });
});

app.post('/unveil', (req, res) => {
    const {responder, client, items} = req.body;
    const url = responders[responder];

    axios({
      method: 'post',
      url: url,
      responseType: 'stream',
      data: {
		client: client,
		items: items,
      }
    })
    .then(function (response) {
	response.data.pipe(res);
    })
    .catch(function (error) {
	console.log(error);
	res.writeHead(500);
	res.end();
    });
});

app.listen(3000, () => {
  console.log(`Example app listening at http://localhost:3000`)
});

