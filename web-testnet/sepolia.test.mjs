import assert from 'node:assert/strict';import {signer,parseTestEth} from './sepolia.mjs';
const from='0x'+'1'.repeat(40),to='0x'+'2'.repeat(40),out='0x'+'a'.repeat(64);
let chain='0x14a34', time=1000, event={}, sent=[], contract='0x', rejectWallet=false;
const methods=[];
const provider={on:(name,f)=>event[name]=f,request:async({method,params})=>{
 methods.push(method);
 switch(method){
  case 'eth_chainId':return chain;
  case 'eth_accounts':case 'eth_requestAccounts':return [from];
  case 'eth_estimateGas':return '0x5208';
  case 'eth_gasPrice':return '0x3b9aca00';
  case 'eth_getBalance':return '0xde0b6b3a7640000';
  case 'eth_getCode':return contract;
  case 'eth_sendTransaction':if(rejectWallet)throw Error('Rejected by owner');sent.push(params[0]);return out;
  default:throw Error('Unexpected method '+method);
 }
}};
const s=signer(provider,{now:()=>time});
assert.equal(parseTestEth('0.000000000000000001'),1n);
for(const n of ['0','0.011','1e-3','-1','0.0000000000000000001'])assert.throws(()=>parseTestEth(n));
await s.connect();
let p=await s.preview(to,'0.001');
assert(!methods.includes('eth_sendTransaction'));
chain='0x2105';await assert.rejects(s.send(p),/mainnet is blocked/i);assert.equal(sent.length,0);
chain='0x14a34';p=await s.preview(to,'0.001');event.accountsChanged();await assert.rejects(s.send(p),/fresh/);
p=await s.preview(to,'0.001');time+=60_001;await assert.rejects(s.send(p),/expired/);
p=await s.preview(to,'0.001');rejectWallet=true;await assert.rejects(s.send(p),/Rejected/);await assert.rejects(s.send(p),/fresh/);
rejectWallet=false;contract='0x1234';await assert.rejects(s.preview(to,'0.001'),/deployed code/);contract='0x';
p=await s.preview(to,'0.001');assert.equal(await s.send(p),out);assert.deepEqual(sent,[{from,to,value:'0x38d7ea4c68000',chainId:'0x14a34'}]);await assert.rejects(s.send(p),/fresh/);
console.log('PASS: Sepolia-only guard, precise amounts, fee and recipient checks, no send before review, expiry, wallet changes, rejection and no duplicate submission.');
