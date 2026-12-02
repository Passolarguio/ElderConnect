# ElderConnect 03J — Mobile conectado ao PostgreSQL

## Mudancas

Backend: `MobileAuthController` oferece `/api/auth/mobile/register`, `/login`, `/refresh` e `/logout`, usando as classes de autenticacao da 03D, sem alterar as rotas Web. Os quatro endpoints retornam ou recebem refresh token opaco no JSON (exceto logout sem resposta), com `Cache-Control: no-store`. O hash continua sendo armazenado em `refresh_sessions`. NENHUMA migracao nova.

Expo: JWT somente em memoria; refresh opaco em `expo-secure-store`, renovado uma unica vez para pedidos concorrentes. O token nao entra no AsyncStorage, URL, logs nem bundle. Eventos, inscricoes, favoritos, perfil e publicacao usam as mesmas rotas Web. Organizador pode consultar participantes dos seus eventos. IA nao e simulada no modo API.

## Instalar

Na raiz do projeto: confirme `git status` limpo e branch `main`; copie a pasta `backend` e a `frontend-mobile` do ZIP, mesclando e substituindo apenas os arquivos. Antes, pare o Java e o Expo. No Mobile, execute `npx expo install expo-secure-store` na pasta `frontend-mobile`; precisa de internet para instalar dependencias no Windows.

## Testar Java

`cd backend`, configure o Maven no PATH e execute `mvn test`. Abra outro terminal e inicie `./postgre_start.ps1`. No primeiro rode `./TESTAR_MOBILE_HTTP.ps1` informando uma conta JA EXISTENTE. O teste nao insere usuarios/eventos.

## Testar Expo

Em `frontend-mobile`: `npm install`, `npx expo install expo-secure-store`, `npm test`, `npm run check`. Copie `.env.example` para `.env` e troque o endereco por seu IP de Wi-Fi do Windows: `ipconfig` (Endereco IPv4 do adaptador ativo). Nao use `localhost` no telefone fisico. Execute `npx expo start --clear` e abra o QR no Expo Go Android (SDK compativel).

O Spring Boot precisa estar acessivel pela rede local. Teste primeiro `http://IP_DO_PC:8080/api/health` no navegador do telefone. Se nao funcionar, verifique mesma rede, firewall e se o PC nao esta em uma rede Wi-Fi de visitantes. Nao abra a API na internet nem desligue o firewall inteiro.

## Teste manual completo

1. Entre no Mobile com a mesma conta USER usada na Web.
2. Consulte o evento real na aba Explorar; favorite e inscreva-se.
3. Atualize a Web: favorito e inscricao devem estar la.
4. Feche e abra novamente o app: a sessao deve ser recuperada.
5. Saia, entre com a conta ORGANIZER, publique um evento, abra participantes e veja nomes dos inscritos.
6. Confira na Web o mesmo evento. Somente ORGANIZER dono deve consultar a lista de nomes.

## Seguranca e limites

- Backend usa o hash do refresh token no PostgreSQL. Refresh em JSON se destina exclusivamente ao app nativo; a Web usa cookie HttpOnly.
- Refresh em SecureStore persiste durante o funcionamento normal, mas pode desaparecer se app for desinstalado. Um logout revoga refresh mas JWT ja emitido continua valido ate expiracao.
- Expo Go e HTTP de LAN servem para desenvolvimento; aplicativo publicado necessita de HTTPS valido (TLS) e configuracao de rede para distribuicao.
- A tela de Machine Learning nao indica resultados de inferencia ate o servico Python estar integrado.
- Validar testes Java, Expo Go no telefone e sincronizacao Web/Mobile antes de commitar na main.
