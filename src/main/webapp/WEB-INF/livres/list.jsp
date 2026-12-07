<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <title>BiblioTech – Catalogue</title>
</head>
<body>
    <h1>Catalogue BiblioTech</h1>

    <c:if test="${not empty sessionScope.message}">
        <p style="background:#e6f4ea;padding:8px;border:1px solid #9c9;">
            <c:out value="${sessionScope.message}" />
        </p>
        <c:remove var="message" scope="session" />
    </c:if>

    <p><a href="<c:url value='/livres/nouveau'/>">+ Ajouter un livre</a></p>

    <table border="1" cellpadding="6">
        <tr>
            <th>Titre</th>
            <th>Auteur</th>
            <th>Année</th>
            <th>Disponibles</th>
            <th>Actions</th>
        </tr>
        <c:forEach items="${livres}" var="livre">
            <tr>
                <td><c:out value="${livre.titre()}" /></td>
                <td><c:out value="${livre.auteur()}" /></td>
                <td><c:out value="${livre.anneePublication()}" /></td>
                <td><c:out value="${livre.exemplairesDisponibles()}" /> / <c:out value="${livre.exemplairesTotal()}" /></td>
                <td>
                    <a href="<c:url value='/livres/${livre.id()}'/>">Voir</a>
                    <a href="<c:url value='/livres/${livre.id()}/edit'/>">Modifier</a>
                    <form method="post" action="<c:url value='/livres/${livre.id()}/delete'/>" style="display:inline">
                        <button type="submit">Supprimer</button>
                    </form>
                </td>
            </tr>
        </c:forEach>
    </table>
</body>
</html>