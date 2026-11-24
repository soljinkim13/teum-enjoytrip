import { spawn } from 'node:child_process';
import { mkdir } from 'node:fs/promises';
import { createServer } from 'node:net';
import { fileURLToPath } from 'node:url';
import { dirname,join } from 'node:path';
const root=dirname(dirname(fileURLToPath(import.meta.url)));
const base=join(root,'03-algorithm');
// Fail fast rather than silently talking to a *stale* Java server from another ZIP.
async function ensureFreePort(port) {
  await new Promise((resolve,reject)=>{
    const probe=createServer();
    probe.once('error',()=>reject(new Error(`Port ${port} is already in use. Stop older TEUM/Java servers before npm run dev:java.`)));
    probe.listen(port,'127.0.0.1',()=>probe.close(resolve));
  });
}
try { await ensureFreePort(Number(process.env.TEUM_JAVA_PORT||8787)); await ensureFreePort(4173); }
catch(error) { console.error(error.message); process.exit(1); }

await mkdir(join(base,'build'),{recursive:true});
const compile=spawn('javac',['-encoding','UTF-8','-d','build','src/Json.java','src/OptimizationEngine.java','src/AlgorithmServer.java','src/AlgorithmSelfTest.java','src/AlgorithmComparison.java'],{cwd:base,stdio:'inherit'});
const exitCode=await new Promise((resolve,reject)=>{compile.on('error',reject);compile.on('exit',code=>resolve(code));});
if(exitCode!==0) process.exit(exitCode||1);
const children=[];
function begin(command,args,cwd) { const p=spawn(command,args,{cwd,stdio:'inherit',env:process.env}); children.push(p); p.on('error',e=>console.error(command,e.message)); return p; }
begin('java',['-cp','build','AlgorithmServer'],base);
begin(process.execPath,['02-frontend/dev-server.mjs'],root);
function stop() { for(const child of children) child.kill('SIGTERM'); }
process.on('SIGINT',()=>{stop();process.exit(0);});
process.on('SIGTERM',()=>{stop();process.exit(0);});
