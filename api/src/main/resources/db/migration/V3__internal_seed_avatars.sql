UPDATE equipe
SET url_image = '/api/avatars/equipe?seed=' || replace(replace(replace(nom, '%', '%25'), '&', '%26'), ' ', '%20')
WHERE url_image IS NULL
   OR url_image LIKE 'https://api.dicebear.com/%';

UPDATE joueur
SET url_avatar = '/api/avatars/joueur?seed=' || replace(replace(replace(tagname, '%', '%25'), '&', '%26'), ' ', '%20')
WHERE url_avatar IS NULL
   OR url_avatar LIKE 'https://api.dicebear.com/%';
