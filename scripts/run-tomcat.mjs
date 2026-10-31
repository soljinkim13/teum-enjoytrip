// Cross-platform local runner. Keys stay in this process environment.
import {readFile,copyFile,access} from 'node:fs/promises';
import {resolve,join,dirname} from 'node:path';import {fileURLToPath} from 'node:url';import {spawn} from 'node:child_process';
const root=resolve(dirname(fileURLToPath(import.meta.url)),'..');
const home=process.argv[2] || process.env.CATALINA_HOME;
if(!home){console.error('Usage: node scripts/run-tomcat.mjs /path/to/apache-tomcat-10.1');process.exit(1);}
const windows=process.platform==='win32';
const script=join(resolve(home),'bin',windows?'catalina.bat':'catalina.sh');await access(script);
try{for(const line of (await readFile(join(root,'.env.local'),'utf8')).replace(/^\uFEFF/,'').split(/\r?\n/)){const s=line.trim();if(!s||s.startsWith('#'))continue;const i=s.indexOf('=');if(i<1)continue;let v=s.slice(i+1).trim();if((v.startsWith('"')&&v.endsWith('"'))||(v.startsWith("'")&&v.endsWith("'")))v=v.slice(1,-1);process.env[s.slice(0,i).trim()]??=v;}}catch(e){if(e.code!=='ENOENT')throw e;}
process.env.TEUM_STORAGE ||= 'memory';
async function run(cmd,args){const child=spawn(cmd,args,{cwd:root,env:process.env,stdio:'inherit',shell:windows});const code=await new Promise((yes,no)=>{child.on('error',no);child.on('exit',yes);});if(code!==0)throw Error(`${cmd} exited ${code}`);}
await run(windows?'mvn.cmd':'mvn',['-f','web-backend/pom.xml','clean','package']);
await copyFile(join(root,'web-backend/target/ROOT.war'),join(resolve(home),'webapps/teum.war'));
console.log('Open http://localhost:8080/teum/index.html');await run(script,['run']);
