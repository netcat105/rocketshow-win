# Rocket Show Webapp

# Run locally

Because of dependency clashes, use --force to install the npm dependencies:

```shell
npm --force install
```

Run it on a local server:

```shell
ng serve
```

`ng serve` serves the web app on <http://localhost:4200> and proxies the API to Rocket Show on port 8080, which must
run. Only the PC itself reaches port 4200; the jar serves the built web app on 8080 to the network.