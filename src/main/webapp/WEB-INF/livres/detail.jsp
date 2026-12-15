<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <title>BiblioTech – <c:out value="${livre.titre}" /></title>
</head>
<body>
    <c:if test="${not empty sessionScope.message}">
        <p style="background:#fde8e8;padding:8px;border:1px solid #d99;">
            <c:out value="${sessionScope.message}" />
        </p>
        <c:remove var="message" scope="session" />
    </c:if>

    <h1><c:out value="${livre.titre}" /></h1>
    <ul>
        <li>Auteur : <c:out value="${livre.auteur}" /></li>
        <li>Année de publication : <c:out value="${livre.anneePublication}" /></li>
        <li>Exemplaires : <c:out value="${livre.exemplairesDisponibles}" /> disponible(s)
            sur <c:out value="${livre.exemplairesTotal}" /></li>
    </ul>

    <h2>Emprunter ce livre</h2>
    <c:choose>
        <c:when test="${livre.exemplairesDisponibles > 0}">
            <form method="post" action="<c:url value='/emprunts'/>">
                <input type="hidden" name="livreId" value="<c:out value='${livre.id}'/>">
                <p>
                    <label>N° de l'étudiant (id : 1 = Alice, 2 = Bob, 3 = Inès)<br>
                        <input type="number" name="etudiantId" min="1" required>
                    </label>
                </p>
                <p>
                    <label>Durée (jours)<br>
                        <input type="number" name="duree" value="14" min="1" max="60" required>
                    </label>
                </p>
                <button type="submit">Emprunter</button>
            </form>
        </c:when>
        <c:otherwise>
            <p>Aucun exemplaire disponible pour le moment.</p>
        </c:otherwise>
    </c:choose>

    <p>
        <a href="<c:url value='/livres/${livre.id}/edit'/>">Modifier</a> |
        <a href="<c:url value='/livres'/>">Retour au catalogue</a>
    </p>
</body>
</html>