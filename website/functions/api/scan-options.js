import { SCAN_CONFIG } from '../../lib/scan-config.js';
function json(data,status=200){return Response.json(data,{status,headers:{'cache-control':'no-store','x-content-type-options':'nosniff'}})}
function equal(a,b){const x=new TextEncoder().encode(String(a)),y=new TextEncoder().encode(String(b));if(x.length!==y.length)return false;let d=0;for(let i=0;i<x.length;i++)d|=x[i]^y[i];return d===0}
function originOk(r){const o=r.headers.get('origin');if(!o)return true;try{return new URL(o).origin===new URL(r.url).origin}catch{return false}}
export function onRequestGet({request,env}){
 if(!originOk(request))return json({error:'درخواست از مبدأ غیرمجاز رد شد.'},403);
 const secret=env.BULLX_ACCESS_CODE;
 if(typeof secret!=='string'||secret.length<24)return json({error:'سرویس اسکن ابری پیکربندی نشده است.'},503);
 if(!equal(request.headers.get('x-bullx-access-code')||'',secret))return json({error:'کد دسترسی معتبر نیست.'},401);
 const chains=Object.entries(SCAN_CONFIG).map(([id,c])=>({id,label:c.label,chainId:c.chainId,native:c.native,defaultPair:c.defaultPair,defaultAmount:c.defaultAmount,tokens:Object.entries(c.tokens).map(([symbol,t])=>({symbol,amounts:t.amounts})),dexes:c.dexes.map(d=>({name:d.name,fees:d.fees}))}));
 return json({mode:'READ_ONLY',scanMode:'GROSS_ONLY',chains,note:'فقط شش شبکه EVM برای اسکن V3 خواندنی فعال‌اند. Solana در این endpoint نیست و TRON/TON فقط health-only هستند.'});
}