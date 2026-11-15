// Cross-platform local runner. Keys stay in this process environment.
import {readFile,copyFile,access,mkdir,cp,writeFile} from 'node:fs/promises';
import {resolve,join,dirname,delimiter} from 'node:path';import {fileURLToPath} from 'node:url';import {spawn,spawnSync} from 'node:child_process';
const root=resolve(dirname(fileURLToPath(import.meta.url)),'..');
const windows=process.platform==='win32';
try{for(const line of (await readFile(join(root,'.env.local'),'utf8')).replace(/^\uFEFF/,'').split(/\r?\n/)){const s=line.trim();if(!s||s.startsWith('#'))continue;const i=s.indexOf('=');if(i<1)continue;let v=s.slice(i+1).trim();if((v.startsWith('"')&&v.endsWith('"'))||(v.startsWith("'")&&v.endsWith("'")))v=v.slice(1,-1);process.env[s.slice(0,i).trim()]??=v;}}catch(e){if(e.code!=='ENOENT')throw e;}
const home=process.argv[2] || process.env.CATALINA_HOME;
if(!home){console.error('Usage: npm run dev:tomcat -- /path/to/apache-tomcat');process.exit(1);}
const tomcatHome=resolve(home);await access(join(tomcatHome,'bin','bootstrap.jar'));
process.env.CATALINA_HOME=tomcatHome;
process.env.TEUM_STORAGE ||= 'mybatis';
async function run(cmd,args){const child=spawn(cmd,args,{cwd:root,env:process.env,stdio:'inherit',shell:windows&&/\.(cmd|bat)$/i.test(cmd)});const code=await new Promise((yes,no)=>{child.on('error',no);child.on('exit',yes);});if(code!==0)throw Error(`${cmd} exited ${code}`);}
const maven=windows?'mvn.cmd':'mvn';
const probe=spawnSync(maven,['--version'],{shell:windows,stdio:'ignore'});
if(probe.status!==0) throw Error('Maven 3.9+ required for Spring/MyBatis WAR. Install Maven and retry.');
await run(maven,['-f','web-backend/pom.xml','clean','package']);
// Keep installed Tomcat applications and configuration untouched.
const tomcatBase=join(root,'web-backend','target','tomcat-local');
for(const folder of ['conf','logs','temp','work','webapps']) await mkdir(join(tomcatBase,folder),{recursive:true});
await cp(join(tomcatHome,'conf'),join(tomcatBase,'conf'),{recursive:true});
const port=Number(process.env.TEUM_HTTP_PORT||18080);
if(!Number.isInteger(port)||port<1024||port>65535) throw Error('TEUM_HTTP_PORT must be 1024–65535');
const configPath=join(tomcatBase,'conf','server.xml');
const serverXml=(await readFile(configPath,'utf8')).replace(/port="8005"/,'port="-1"').replace(/port="8080"/,`address="127.0.0.1" port="${port}"`);
await writeFile(configPath,serverXml);
await copyFile(join(root,'web-backend/target/ROOT.war'),join(tomcatBase,'webapps/teum.war'));
const classpath=['bootstrap.jar','tomcat-juli.jar'].map(name=>join(tomcatHome,'bin',name)).join(delimiter);
console.log(`Open http://127.0.0.1:${port}/teum/index.html`);
await run('java',['-Dfile.encoding=UTF-8','-Djava.util.logging.manager=org.apache.juli.ClassLoaderLogManager',`-Dcatalina.home=${tomcatHome}`,`-Dcatalina.base=${tomcatBase}`,`-Djava.util.logging.config.file=${join(tomcatBase,'conf','logging.properties')}`,'-cp',classpath,'org.apache.catalina.startup.Bootstrap','start']);
