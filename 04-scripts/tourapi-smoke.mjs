// Run with a live TEUM Node or Tomcat server and configured TOUR_API_KEY.
const base = (process.env.TEUM_BASE_URL || 'http://localhost:4173').replace(/\/$/, '');
async function request(endpoint, params = {}) {
  const url = new URL(base+'/api/external/tour/'+endpoint);
  for (const [k,v] of Object.entries(params))url.searchParams.set(k,String(v));
  const response=await fetch(url);
  const text=await response.text();
  if (!response.ok) throw new Error('HTTP '+response.status+' '+text.slice(0,200));
  const value=JSON.parse(text);
  if (value?.response?.header?.resultCode !== '0000') throw new Error('TourAPI '+JSON.stringify(value?.response?.header));
  return value?.response?.body;
}
try{
  const r=await request('ldongCode2',{lDongListYn:'N',numOfRows:10,pageNo:1,MobileOS:'WEB',MobileApp:'TEUM',_type:'json'});
  console.log('PASS TourAPI region count:',r?.totalCount??'unknown');
}catch(e){console.error('FAIL TourAPI',e.message);process.exitCode=1;}
