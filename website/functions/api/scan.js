import { SCAN_CONFIG } from '../../lib/scan-config.js';
const ERC20=['function symbol() view returns (string)','function decimals() view returns (uint8)'];
const FACTORY=['function getPool(address,address,uint24) view returns (address)'];
const QUOTER=['function factory() view returns (address)','function quoteExactInputSingle((address tokenIn,address tokenOut,uint256 amountIn,uint24 fee,uint160 sqrtPriceLimitX96) params) returns (uint256 amountOut,uint160 sqrtPriceX96After,uint32 initializedTicksCrossed,uint256 gasEstimate)'];
const POOL=['function token0() view returns (address)','function token1() view returns (address)','function fee() view returns (uint24)','function liquidity() view returns (uint128)'];
const seen=new Map();
const json=(data,status=200)=>Response.json(data,{status,headers:{'cache-control':'no-store','x-content-type-options':'nosniff'}});
function equal(a,b){const x=new TextEncoder().encode(String(a)),y=new TextEncoder().encode(String(b));if(x.length!==y.length)return false;let d=0;for(let i=0;i<x.length;i++)d|=x[i]^y[i];return d===0}
function originOk(r){const o=r.headers.get('origin');if(!o)return true;try{return new URL(o).origin===new URL(r.url).origin}catch{return false}}
async function readJson(r){const rd=r.body?.getReader();if(!rd)throw 400;const chunks=[];let n=0;while(true){const{done,value}=await rd.read();if(done)break;n+=value.byteLength;if(n>2048){await rd.cancel();throw 413}chunks.push(value)}const b=new Uint8Array(n);let p=0;for(const c of chunks){b.set(c,p);p+=c.length}try{return JSON.parse(new TextDecoder().decode(b))}catch{throw 400}}
function rateOk(r){const k=r.headers.get('cf-connecting-ip')||'unknown';const n=Date.now(),p=seen.get(k)||0;if(n-p<15000)return false;seen.set(k,n);if(seen.size>1000)for(const [key,time] of seen)if(n-time>60000)seen.delete(key);return true}
function percent(p,a){const v=p*1000000n/a,sg=v<0n?'-':'';const x=v<0n?-v:v;return sg+(x/10000n)+'.'+String(x%10000n).padStart(4,'0')}
async function code(provider,address,label,block){if(await provider.getCode(address,block)==='0x')throw Error(label+' bytecode missing')}
async function quote(Contract,provider,dex,tokenIn,tokenOut,amount,fee,block){const q=new Contract(dex.quoter,QUOTER,provider);const r=await q.quoteExactInputSingle.staticCall({tokenIn,tokenOut,amountIn:amount,fee,sqrtPriceLimitX96:0},{blockTag:block});return{out:BigInt(r.amountOut),gas:BigInt(r.gasEstimate)}}
export async function onRequestPost({request,env}){
 if(!originOk(request))return json({error:'Origin denied'},403);
 const secret=env.BULLX_ACCESS_CODE;if(typeof secret!=='string'||secret.length<24)return json({error:'Cloud scan is not configured'},503);
 if(!equal(request.headers.get('x-bullx-access-code')||'',secret))return json({error:'Invalid access code'},401);
 if(!rateOk(request))return json({error:'Wait 15 seconds between scan requests'},429);
 let input;try{input=await readJson(request)}catch(e){return json({error:e===413?'Request too large':'Invalid JSON'},e===413?413:400)}
 const key=typeof input.chain==='string'?input.chain.toLowerCase():'',chain=SCAN_CONFIG[key];if(!chain)return json({error:'Unsupported chain'},400);
 const a=String(input.tokenIn||chain.defaultPair[0]).toUpperCase(),b=String(input.tokenOut||chain.defaultPair[1]).toUpperCase();
 if(a===b||!chain.tokens[a]||!chain.tokens[b])return json({error:'Unsupported token pair'},400);
 const amountText=String(input.amount||chain.defaultAmount);if(!chain.tokens[a].amounts.includes(amountText))return json({error:'Amount not allowed for this token'},400);
 const stable=(a==='USDT'&&b==='USDC')||(a==='USDC'&&b==='USDT'),candidateFees=stable?[100,500]:[500,3000];
 const dexCandidates=chain.dexes.flatMap(d=>candidateFees.filter(f=>d.fees.includes(f)).map(f=>({...d,fee:f})));
 if(!dexCandidates.length)return json({error:'No configured V3 pools'},503);
 const {Contract,JsonRpcProvider,formatUnits,parseUnits}=await import('ethers');
 const provider=new JsonRpcProvider(chain.rpc,undefined,{batchMaxCount:25,cacheTimeout:-1});
 try{
  const [network,block]=await Promise.all([provider.getNetwork(),provider.getBlockNumber()]);
  if(Number(network.chainId)!==chain.chainId)throw Error('RPC chain ID mismatch');
  const ti=chain.tokens[a],to=chain.tokens[b],ci=new Contract(ti.address,ERC20,provider),co=new Contract(to.address,ERC20,provider);
  await Promise.all([code(provider,ti.address,a,block),code(provider,to.address,b,block)]);
  const [[si,di],[so,doo]]=await Promise.all([Promise.all([ci.symbol({blockTag:block}),ci.decimals({blockTag:block})]),Promise.all([co.symbol({blockTag:block}),co.decimals({blockTag:block})])]);
  const id=Number(di),od=Number(doo);if(!Number.isInteger(id)||!Number.isInteger(od)||id<0||od<0||id>36||od>36)throw Error('Unsupported token decimals');
  const amount=parseUnits(amountText,id),pools=[];
  for(const d of dexCandidates){
   try{
    await Promise.all([code(provider,d.factory,d.name+' factory',block),code(provider,d.quoter,d.name+' quoter',block)]);
    const q=new Contract(d.quoter,QUOTER,provider),linked=await q.factory({blockTag:block});if(linked.toLowerCase()!==d.factory.toLowerCase())continue;
    const f=new Contract(d.factory,FACTORY,provider),address=await f.getPool(ti.address,to.address,d.fee,{blockTag:block});
    if(!address||address.toLowerCase()==='0x0000000000000000000000000000000000000000')continue;
    await code(provider,address,d.name+' pool',block);
    const p=new Contract(address,POOL,provider),[t0,t1,fee,liq]=await Promise.all([p.token0({blockTag:block}),p.token1({blockTag:block}),p.fee({blockTag:block}),p.liquidity({blockTag:block})]);
    const want=[ti.address.toLowerCase(),to.address.toLowerCase()].sort(),got=[t0.toLowerCase(),t1.toLowerCase()].sort();
    if(got[0]!==want[0]||got[1]!==want[1]||Number(fee)!==d.fee||BigInt(liq)<=0n)continue;
    pools.push({dex:d.name,quoter:d.quoter,fee:d.fee,pool:address,liquidity:BigInt(liq).toString()});
   }catch{}
  }
  if(pools.length<2)return json({mode:'READ_ONLY',profitability:'GROSS_ONLY',chain:key,chainLabel:chain.label,chainId:chain.chainId,blockNumber:block,observedAt:new Date().toISOString(),pair:a+'/'+b,amountIn:amountText,scannedPools:pools.length,opportunityCount:0,opportunities:[],note:'At least two live fee-tier pools are needed. No route result does not prove that no opportunity exists elsewhere.'});
  const routes=[];
  const directions=[[a,b,ti.address,to.address,id,od,amount],[b,a,to.address,ti.address,od,id,parseUnits(chain.tokens[b].amounts[0],od)]];
  for(const [inSym,outSym,inAddr,outAddr,inDec,outDec,size] of directions){
   const first=await Promise.all(pools.map(async p=>{try{return{pool:p,...await quote(Contract,provider,p,inAddr,outAddr,size,p.fee,block)}}catch{return null}}));
   const valid=first.filter(Boolean);
   for(const buy of valid){
    const sells=await Promise.all(valid.filter(x=>x.pool.pool!==buy.pool.pool).map(async sell=>{try{
     const q=await quote(Contract,provider,sell.pool,outAddr,inAddr,buy.out,sell.pool.fee,block),gross=q.out-size;
     return{pair:inSym+'→'+outSym+'→'+inSym,inputToken:inSym,outputToken:outSym,inputAmount:formatUnits(size,inDec),buy:{dex:buy.pool.dex,fee:buy.pool.fee,pool:buy.pool.pool,quoteOut:formatUnits(buy.out,outDec)},sell:{dex:sell.pool.dex,fee:sell.pool.fee,pool:sell.pool.pool,quoteOut:formatUnits(q.out,inDec)},grossProfit:formatUnits(gross,inDec),grossProfitPercent:percent(gross,size),gasEstimate:(buy.gas+q.gas).toString(),positive:gross>0n};
    }catch{return null}}));
    routes.push(...sells.filter(Boolean));
   }
  }
  const opportunities=routes.filter(x=>x.positive).sort((x,y)=>BigInt(x.grossProfit.replace('.',''))>BigInt(y.grossProfit.replace('.',''))?-1:1).slice(0,8).map(({positive,...r})=>r);
  return json({mode:'READ_ONLY',profitability:'GROSS_ONLY',chain:key,chainLabel:chain.label,chainId:chain.chainId,blockNumber:block,observedAt:new Date().toISOString(),pair:si+'/'+so,amountIn:amountText,scannedPools:pools.length,opportunityCount:opportunities.length,opportunities,note:'Gross V3 quote comparison only. Gas, L1 fees, final slippage, flash-loan fees, MEV and execution risk are not deducted. No transaction is created, signed or sent.'});
 }catch(e){return json({error:'Scan failed: '+String(e?.shortMessage||e?.message||e).slice(0,200),chain:key,mode:'READ_ONLY'},502)}finally{provider.destroy()}
}