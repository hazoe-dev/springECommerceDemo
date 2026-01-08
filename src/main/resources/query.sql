SELECT *
FROM product
WHERE search_vector @@ plainto_tsquery('phone');
