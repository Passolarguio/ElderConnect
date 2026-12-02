import * as SecureStore from 'expo-secure-store';
import {createNativeSessionApi} from './nativeSessionApi';

// Use npx expo install expo-secure-store antes de executar o aplicativo.
export const httpApi=createNativeSessionApi({
  baseUrl:process.env.EXPO_PUBLIC_API_URL||'http://localhost:8080',
  secureStore:SecureStore
});
