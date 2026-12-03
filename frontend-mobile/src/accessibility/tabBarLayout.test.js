import {test} from 'node:test';
import assert from 'node:assert/strict';
import {getTabBarLayout} from './tabBarLayout.js';

test('reserva espaco no Android mesmo se Expo Go informar inset zero',()=>{
 const bar=getTabBarLayout(0,1,'android');
 assert.ok(bar.paddingBottom>=24);
 assert.ok(bar.height>=94);
});

test('usa todo o inset de navegacao com tres botoes',()=>{
 const bar=getTabBarLayout(48,1,'android');
 assert.equal(bar.paddingBottom,48);
 assert.equal(bar.height,118);
});

test('cresce quando a fonte do Android e ampliada',()=>{
 const regular=getTabBarLayout(30,1,'android');
 const large=getTabBarLayout(30,1.8,'android');
 assert.ok(large.height>regular.height);
 assert.equal(large.paddingBottom,regular.paddingBottom);
});

test('respeita o indicador de inicio do iPhone',()=>{
 const bar=getTabBarLayout(34,1,'ios');
 assert.equal(bar.paddingBottom,34);
 assert.equal(bar.height,104);
});

test('insets invalidos nao causam alturas negativas',()=>{
 const bar=getTabBarLayout(NaN,-4,'android');
 assert.ok(Number.isFinite(bar.height));
 assert.ok(bar.height>0);
});
