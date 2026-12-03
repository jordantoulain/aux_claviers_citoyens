# Politique de sécurité (`SECURITY.md`)

## Versions supportées

Le projet **Aux Claviers Citoyens** est actuellement en phase de développement actif. Les correctifs de sécurité sont appliqués en priorité sur la branche principale :

| Version / Branche | Supportée |
| :--- | :--- |
| `main` (développement actif) | ✅ Oui |
| Versions antérieures | ❌ Non |

---

## Signaler une vulnérabilité

**Merci de ne pas ouvrir d'issue publique** pour signaler une faille de sécurité afin d'éviter toute exploitation avant correction.

Pour signaler une vulnérabilité de manière responsable :
1. Utilisez l'onglet **Security > Advisories > Report a vulnerability** sur le dépôt GitHub :
   [Signaler une vulnérabilité en privé](https://github.com/jordantoulain/aux_claviers_citoyens/security/advisories/new)
2. Si l'option n'est pas disponible, contactez directement les mainteneurs du projet :
   - `@jordantoulain`
   - `@Nykolyro`

### Informations utiles à inclure dans votre signalement
- Description claire de la vulnérabilité et de son impact potentiel (ex. contournement d'authentification, injection SQL, fuite de session, exposition de secrets) ;
- Étapes détaillées pour reproduire le problème (requêtes HTTP, configuration Docker/environnement) ;
- Captures d'écran ou preuve de concept (*PoC*) minimale le cas échéant ;
- Suggestion de correctif si vous en avez identifié une.

### Délais de prise en charge indicatifs
- **Accusé de réception** : sous 72 heures ouvrées.
- **Évaluation et planification du correctif** : sous 7 jours.
- **Publication du correctif** : dès que la correction est testée et validée avec les mainteneurs.

---

## Bonnes pratiques de sécurité du projet

Dans le cadre du cahier des charges développement **Aux Claviers Citoyens** :

- **Contrôle d'accès API (Spring Boot / Spring Security)** : la consultation des données publiques (tournois, jeux, matchs, classements) via les routes `GET` est libre pour la partie **Next.js Client** et le client mobile, mais toute opération de création, modification ou suppression (utilisée par la partie **Next.js Admin** protégée) doit être strictement restreinte aux utilisateurs administrateurs authentifiés, avec une configuration CORS limitée aux origines autorisées (Next.js Client, Next.js Admin avec `credentials` activés pour les cookies de session, et React Native).
- **Gestion des sessions et mots de passe** :
  - Les mots de passe utilisateurs doivent respecter une longueur comprise entre **8 et 48 caractères** et être stockés uniquement sous forme hachée (BCrypt / Argon2 via Spring Security).
  - Les cookies de session doivent être configurés avec les attributs de sécurité appropriés (`HttpOnly`, `SameSite`, et `Secure` en HTTPS).
- **Gestion des secrets et variables d'environnement** :
  - Ne jamais commiter de mots de passe réels, clés secrètes de session, certificats mobiles (`.jks`, `.p12`, `.p8`) ou identifiants de base de données dans le dépôt Git.
  - Utiliser [`.env.example`](./.env.example) uniquement comme modèle sans secrets, et renseigner les valeurs réelles dans `.env` (ou `.env.*.local`), ignorés par Git.
  - Ne jamais exposer de variables privées côté client Next.js (`NEXT_PUBLIC_*`) ou dans le bundle React Native.
  - Remplacer impérativement les identifiants par défaut de `docker-compose.yml` (`POSTGRES_PASSWORD`, `PGADMIN_PASSWORD`) avant tout déploiement hors poste local.
- **Déploiement Docker ([`docker-compose.yml`](./docker-compose.yml))** :
  - Limiter les ports exposés (`5432` PostgreSQL, `5050` pgAdmin) au strict nécessaire et éviter d'exposer pgAdmin publiquement en production.
  - Maintenir les images de base et dépendances à jour via Dependabot.
