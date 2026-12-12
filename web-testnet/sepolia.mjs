export const CHAIN_ID=84532n;
const HEX_CHAIN='0x14a34';
const MAX_VALUE=10000000000000000n;
const address=/^0x[0-9a-f]{40}$/i, hash=/^0x[0-9a-f]{64}$/i, quantity=/^0x(?:0|[1-9a-f][0-9a-f]*)$/i;
const reject=(ok,message)=>{if(!ok)throw Error(message);};
const q=x=>{reject(typeof x==='string'&&quantity.test(x),'Invalid wallet response');return BigInt(x);};
const hex=x=>'0x'+x.toString(16);
export function parseTestEth(s){
 reject(typeof s==='string'&&/^(?:0|[1-9][0-9]{0,4})(?:\.[0-9]{1,18})?$/.test(s),'Enter a decimal amount in test ETH');
 const [w,f='']=s.split('.');
 const v=BigInt(w)*10n**18n+BigInt(f.padEnd(18,'0'));
 reject(v>0n&&v<=MAX_VALUE,'Amount must be between 1 wei and 0.01 test ETH');return v;
}
export function signer(provider,{now=()=>Date.now()}={}){
 reject(provider&&typeof provider.request==='function'&&typeof provider.on==='function','Open in a browser wallet to test signing');
 let generation=0, pending=null, sending=false;
 const invalidate=()=>{generation++;pending=null;};
 for(const event of ['accountsChanged','chainChanged','disconnect'])provider.on(event,invalidate);
 const req=(method,params=[])=>provider.request({method,params});
 async function session(ask=false){
  reject(q(await req('eth_chainId'))===CHAIN_ID,'Switch your wallet to Base Sepolia manually. Mainnet is blocked.');
  const a=await req(ask?'eth_requestAccounts':'eth_accounts');
  reject(Array.isArray(a)&&typeof a[0]==='string'&&address.test(a[0]),'No wallet account selected');
  reject(q(await req('eth_chainId'))===CHAIN_ID,'Wallet network changed; mainnet is blocked.');
  return a[0];
 }
 return Object.freeze({
  async connect(){return session(true);},
  invalidate,
  async preview(to,amt){
   reject(!sending,'A wallet request is in progress');
   invalidate();const g=generation;
   reject(typeof to==='string'&&address.test(to)&&!/^(0x)0{40}$/i.test(to),'Enter a nonzero recipient address');
   const value=parseTestEth(amt),from=await session(), tx=Object.freeze({from,to,value:hex(value),chainId:HEX_CHAIN});
   const [gas,gasPrice,balance,code]=await Promise.all([req('eth_estimateGas',[tx]),req('eth_gasPrice'),req('eth_getBalance',[from,'latest']),req('eth_getCode',[to,'latest'])]);
   reject(code==='0x','This test only sends native ETH to addresses without deployed code');
   const gLimit=q(gas),gPrice=q(gasPrice);
   reject(gLimit===21000n&&gPrice>0n&&gPrice<=30_000_000_000n,'Unexpected fee estimate');reject(q(balance)>=value+gLimit*gPrice,'Not enough test ETH for this amount and estimated gas');
   reject(g===generation,'Wallet changed; preview again');
   const view=Object.freeze({chainId:'84532',from,to,wei:value.toString(),estimatedExecutionFeeWei:(gLimit*gPrice).toString(),expiresAt:now()+60_000});
   pending={view,tx,g};return view;
  },
  async send(view){
   reject(!sending&&pending&&pending.view===view,'Review a fresh transfer first');
   const record=pending;pending=null;sending=true;
   try{
    reject(now()<=record.view.expiresAt,'Preview expired. Review again.');
    const a=await session();
    reject(generation===record.g&&a.toLowerCase()===record.tx.from.toLowerCase()&&now()<=record.view.expiresAt,'Wallet or preview changed. Review again.');
    const result=await req('eth_sendTransaction',[record.tx]);
    reject(typeof result==='string'&&hash.test(result),'Wallet returned no valid transaction hash. Check your wallet before retrying.');
    return result;
   }finally{sending=false;}
  }
 });
}
